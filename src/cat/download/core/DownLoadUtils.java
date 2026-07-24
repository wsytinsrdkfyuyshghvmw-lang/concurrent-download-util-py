package cat.download.core;

import cat.download.util.HttpUtils;
import cat.download.util.LogUtils;

import java.awt.desktop.SystemSleepEvent;
import java.io.*;
import java.nio.channels.FileChannel;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

import static cat.download.constant.Constant.*;

public class DownLoadUtils {

    private static final ScheduledExecutorService s = Executors.newScheduledThreadPool(1);

    private static final DownLoadThreadPool t = new DownLoadThreadPool();







    public static void partitionDownLoad(String url, String pathPre) throws InterruptedException {
        ProxyIpPool proxyIpPool = new ProxyIpPool();
        String httpFileName = HttpUtils.getFileName(url);
        long contentLength = HttpUtils.getContentLength(url);


        String savePath;
        if (pathPre == null || "no".equals(pathPre)) {
            savePath = DEFAULT_PATH;
        } else {
            if (!pathPre.endsWith("\\") && !pathPre.endsWith("/")) {
                savePath = pathPre + "\\";
            } else {
                savePath = pathPre;
            }
        }
        // 确保目录存在
        File dir = new File(savePath);
        if (!dir.exists()) {
            dir.mkdirs();
        }

        DownLoadFragment fragment = new DownLoadFragment(contentLength, PARTITION_COUNT);
        LinkedBlockingQueue<DownLoadFragment.Partition> partitions = fragment.getPartitions();
        DownLoadInfoThread downLoadInfoTask = new DownLoadInfoThread(contentLength);
        s.scheduleAtFixedRate(downLoadInfoTask, 0, 1, TimeUnit.SECONDS);

        CountDownLatch latch = new CountDownLatch(partitions.size());
        List<File> files = new CopyOnWriteArrayList<>();
        AtomicInteger partitionName = new AtomicInteger(1);
        AtomicLong processCounter = new AtomicLong(0L);

        try {
            while (!partitions.isEmpty()) {
                DownLoadFragment.Partition partition = partitions.poll();
                if (partition == null) break;

                int index = partitionName.getAndIncrement();

                // 代理判空
                ProxyIpPool.ProxyInfo proxy = proxyIpPool.getProxy();
                String proxyHost = (proxy != null && proxy.isAvailable()) ? proxy.getIp() : null;
                int proxyPort = (proxy != null && proxy.isAvailable()) ? proxy.getPort() : 0;

                String finalPathPre = savePath;
                t.execute(() -> {
                    String path = null;
                    HttpUtils.DownLoadResponse httpClient = null;
                    boolean success = false;

                    try {
                        // 先拼好完整路径
                        path = finalPathPre + httpFileName + index;

                        // 使用代理或直连
                        if (proxyHost != null) {
                            LogUtils.info("分片 {} 使用代理: {}:{}", index, proxyHost, proxyPort);
                            httpClient = HttpUtils.getHttpClientWithRange(
                                    url,
                                    partition.getStart(),
                                    partition.getEnd(),
                                    proxyHost,
                                    proxyPort
                            );
                        } else {
                            LogUtils.info("分片 {} 使用直连", index);
                            httpClient = HttpUtils.getHttpClientWithRange(
                                    url,
                                    partition.getStart(),
                                    partition.getEnd(),
                                    null,
                                    0
                            );
                        }

                        LogUtils.info("第{}个数据->start:{}, end:{}", index, partition.getStart(), partition.getEnd());

                        try (InputStream is = httpClient.getInputStream();
                             FileOutputStream fos = new FileOutputStream(path);
                             BufferedOutputStream bos = new BufferedOutputStream(fos)) {

                            byte[] buffer = new byte[BUFFER_SIZE];
                            int bytesRead;
                            long totalRead = 0;
                            long lastUpdate = 0;

                            while ((bytesRead = is.read(buffer)) != -1) {
                                totalRead += bytesRead;
                                processCounter.addAndGet(bytesRead);

                                if ((totalRead - lastUpdate) >= MB / 20) {
                                    downLoadInfoTask.setCurFileSize(processCounter.get());
                                    lastUpdate = totalRead;
                                }
                                bos.write(buffer, 0, bytesRead);
                            }
                        }

                        success = true;
                        files.add(new File(path));
                        LogUtils.info("分片 {} 完成: {}MB", index, new File(path).length() / MB);

                    } catch (FileNotFoundException e) {
                        LogUtils.error("文件未找到: {}", httpFileName);
                    } catch (Exception e) {
                        LogUtils.error("分片 {} 下载失败: {}", index, e.getMessage());
                    } finally {
                        // 标记代理状态
                        if (proxy != null) {
                            if (success) {
                                proxyIpPool.markSuccess(proxy);
                            } else {
                                proxyIpPool.markFailed(proxy);
                            }
                        }

                        if (httpClient != null) {
                            try { httpClient.getInputStream().close(); } catch (IOException ignored) {}
                        }
                        latch.countDown();
                        //
                        if (path != null) {
                            files.add(new File(path));
                        }
                    }
                });
            }
        } catch (Exception e) {
            throw new RuntimeException(e);
        }

        latch.await();
        LogUtils.info("下载完成");
        t.shutdown();
        s.shutdownNow();

        //用 savePath 而不是 DEFAULT_PATH
        mergeFiles(files, savePath + httpFileName);
    }

    private static void mergeFiles(List<File> files, String newFilePath) {
        if (files == null || files.isEmpty()) {
            LogUtils.error("分片列表为空");
            return;
        }

        List<File> sortedFiles = new ArrayList<>(files);
        sortedFiles.sort((f1, f2) -> {
            int num1 = extractNumber(f1.getName());
            int num2 = extractNumber(f2.getName());
            return Integer.compare(num1, num2);
        });

        LogUtils.info("开始合并 {} 个分片...", sortedFiles.size());

        try (RandomAccessFile raf = new RandomAccessFile(newFilePath, "rw");
             FileChannel out = raf.getChannel()) {

            for (File part : sortedFiles) {
                if (!part.exists()) {
                    LogUtils.error("分片不存在: {}", part.getAbsolutePath());
                    return;
                }
                try (FileChannel in = new FileInputStream(part).getChannel()) {
                    long size = in.size();
                    long transferred = 0;
                    while (transferred < size) {
                        long n = in.transferTo(transferred, size - transferred, out);
                        if (n <= 0) break;
                        transferred += n;
                    }
                }
                out.force(true);
            }
            out.force(true);

        } catch (IOException e) {
            LogUtils.error("合并失败: {}", e.getMessage());
            e.printStackTrace();
            return;
        }

        for (File file : sortedFiles) {
            if (file.exists() && !file.delete()) {
                LogUtils.error("删除分片失败: {}", file.getName());
            }
        }

        LogUtils.info("合并完成: {}, 大小: {}MB", newFilePath, new File(newFilePath).length() / MB);
    }

    private static int extractNumber(String fileName) {
        java.util.regex.Pattern pattern = java.util.regex.Pattern.compile("(\\d+)$");
        java.util.regex.Matcher matcher = pattern.matcher(fileName);
        if (matcher.find()) {
            return Integer.parseInt(matcher.group(1));
        }
        return 0;
    }


    public static void download(String url) {
        //获取文件名
        String httpFileName = HttpUtils.getFileName(url);



        String filePath = DEFAULT_PATH + httpFileName;

        DownLoadInfoThread downLoadInfoTask = null;

        HttpUtils.DownLoadResponse httpClient = null;


        try{
         httpClient = HttpUtils.getHttpClient(url);

            downLoadInfoTask = new DownLoadInfoThread(httpClient.getContentLength());
            s.scheduleAtFixedRate(downLoadInfoTask::run, 1 ,1, TimeUnit.SECONDS);
        }catch (Exception e) {
            LogUtils.error("IO异常");
        }

        long start = System.currentTimeMillis();

        try(
            InputStream is = httpClient.getInputStream();
            FileOutputStream fos = new FileOutputStream(filePath);
            BufferedOutputStream bos = new BufferedOutputStream(fos);
                ){
            byte[] buffer = new byte[BUFFER_SIZE];
            int byteRead;
            long totalRead = 0;
            long lastRead = -1;
            while ((byteRead = is.read(buffer)) != -1) {
                totalRead += byteRead;

                // 每 100kB 更新一次进度，减少通信开销
                if ((totalRead - lastRead) >= MB/20) {
                    downLoadInfoTask.setCurFileSize(totalRead);
                    lastRead = totalRead;
                }
                bos.write(buffer, 0, byteRead);

            }




        }catch (FileNotFoundException fne) {
            LogUtils.error("文件未找到:{}", httpFileName);
        }catch (Exception e) {
            LogUtils.error("下载失败");
        } finally {
            LogUtils.info("下载完成");
            s.shutdownNow();
            LogUtils.info("总花费:{}s", (System.currentTimeMillis() - start) /1000);
        }



    }
}
