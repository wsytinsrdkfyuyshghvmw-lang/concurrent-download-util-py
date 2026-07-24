package cat.download.Test;

import cat.download.core.DownLoadFragment;
import cat.download.core.DownLoadThreadPool;
import cat.download.util.HttpUtils;
import cat.download.util.LogUtils;

import java.util.Scanner;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.atomic.AtomicInteger;

public class pdTest {

    static void main() {
        System.out.println("请输入下载链接");
        Scanner sc = new Scanner(System.in);
        String url = sc.next();

        long contentLength = HttpUtils.getContentLength(url);

        DownLoadFragment fragment = new DownLoadFragment(contentLength, 10);



        LinkedBlockingQueue<DownLoadFragment.Partition> partitions = fragment.getPartitions();

        DownLoadThreadPool p = new DownLoadThreadPool();

        AtomicInteger c = new AtomicInteger(1);

        while (!partitions.isEmpty()) {
            DownLoadFragment.Partition poll = partitions.poll();
            int index = c.getAndIncrement();
            p.execute(()->{
                LogUtils.info("第{}个数据->start:{}, end:{}", index, poll.getStart(), poll.getEnd());
            });


        }

        p.shutdown();



    }
}
