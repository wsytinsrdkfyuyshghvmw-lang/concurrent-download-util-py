package cat.download.util;

import java.io.IOException;
import java.io.InputStream;
import java.net.*;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.List;
import java.util.Optional;

import static cat.download.constant.Constant.EDGE_18_WIN10;
import static cat.download.constant.Constant.USER_AGENT;

public class HttpUtils {


    private static final HttpClient client = HttpClient.newBuilder()
            .followRedirects(HttpClient.Redirect.NORMAL)
            .build();


    public static class DownLoadResponse {
        private final InputStream inputStream;
        private final long contentLength;

        public InputStream getInputStream() {
            return inputStream;
        }

        public long getContentLength() {
            return contentLength;
        }

        public DownLoadResponse(InputStream inputStream, long contentLength) {
            this.inputStream = inputStream;
            this.contentLength = contentLength;
        }
    }




    /**
     * 获取 URL 对应资源的内容长度（文件大小）
     * 自动支持重定向
     *
     * @param url 资源 URL
     * @return 内容长度（字节），如果获取失败返回 -1
     */
    public static long getContentLength(String url) {
        try {
            HttpRequest request = HttpRequest
                    .newBuilder()
                    .uri(URI.create(url))
                    .header(USER_AGENT, EDGE_18_WIN10)
                    .method("HEAD", HttpRequest.BodyPublishers.noBody())  // HEAD 请求只拿响应头，不下载内容
                    .build();

            HttpResponse<Void> response = client.send(request, HttpResponse.BodyHandlers.discarding());

            // 从响应头获取 Content-Length
            Optional<String> contentLengthHeader = response.headers().firstValue("Content-Length");
            return contentLengthHeader.map(Long::parseLong).orElse(-1L);

        } catch (Exception e) {
            // 如果 HEAD 请求失败（某些服务器不支持），可以降级用 GET 但只读头
            // 或者直接返回 -1
            System.err.println("获取 Content-Length 失败: " + e.getMessage());
            return -1L;
        }
    }


    public static boolean isSupportRange(String url) throws IOException, InterruptedException {
        String range = "bytes=" + 0 + "-" + 1;

        HttpRequest request = HttpRequest
                .newBuilder()
                .uri(URI.create(url))
                .header(USER_AGENT, EDGE_18_WIN10)
                .header("range", range)
                .build();

        HttpResponse<InputStream> response = client.send(request,
                HttpResponse.BodyHandlers.ofInputStream());

        int statusCode = response.statusCode();
        return statusCode == 206;
    }

    // 自动支持重定向
    public static DownLoadResponse getHttpClient(String url) throws IOException, InterruptedException {

        HttpRequest request = HttpRequest
                .newBuilder()
                .uri(URI.create(url))
                .header(USER_AGENT, EDGE_18_WIN10)
                .build();
        HttpResponse<InputStream> response = client.send(request, HttpResponse.BodyHandlers.ofInputStream());

        // 从响应头获取 Content-Length
        Optional<String> contentLengthHeader = response.headers().firstValue("Content-Length");
        long contentLength = contentLengthHeader.map(Long::parseLong).orElse(-1L);

        return new DownLoadResponse(response.body(), contentLength);
    }


    public static DownLoadResponse getHttpClientWithRange(String url, long start, long end,
                                                          String proxyHost, int proxyPort)
            throws IOException, InterruptedException {

        HttpClient httpClient;
        if (proxyHost != null && !proxyHost.isEmpty()) {
            //手动构造 SOCKS5 ProxySelector
            ProxySelector ps = new ProxySelector() {
                @Override
                public List<Proxy> select(URI uri) {
                    return List.of(new Proxy(Proxy.Type.SOCKS, new InetSocketAddress(proxyHost, proxyPort)));
                }
                @Override
                public void connectFailed(URI uri, SocketAddress sa, IOException ioe) {}
            };
            httpClient = HttpClient.newBuilder()
                    .proxy(ps)
                    .followRedirects(HttpClient.Redirect.NORMAL)
                    .build();
        } else {
            httpClient = client;
        }

        String range = "bytes=" + start + "-" + (end >= 0 ? String.valueOf(end) : "");

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .header(USER_AGENT, EDGE_18_WIN10)
                .header("Range", range)
                .build();

        HttpResponse<InputStream> response = httpClient.send(request,
                HttpResponse.BodyHandlers.ofInputStream());

        long contentLength = response.headers()
                .firstValue("Content-Length")
                .map(Long::parseLong)
                .orElse(-1L);

        return new DownLoadResponse(response.body(), contentLength);
    }

    /**
     * 从 URL 中提取文件名
     * 支持：
     * 1. 普通路径：https://example.com/file.zip → file.zip
     * 2. 带查询参数：https://example.com/download?file=test.exe → test.exe
     * 3. URL 编码：https://example.com/%E6%96%87%E4%BB%B6.zip → 文件.zip
     */
    public static String getFileName(String url) {
        try {
            // 1. 先尝试从查询参数中提取（如 file=xxx 或 filename=xxx）
            String query = new URI(url).getQuery();
            if (query != null) {
                String[] params = query.split("&");
                for (String param : params) {
                    // 匹配 file= 或 filename= 参数
                    if (param.startsWith("file=") || param.startsWith("filename=")) {
                        String encoded = param.substring(param.indexOf("=") + 1);
                        return decodeAndExtract(encoded);
                    }
                }
            }

            // 2. 从路径中提取（去掉查询参数）
            String path = new URI(url).getPath();
            String fileName = path.substring(path.lastIndexOf('/') + 1);

            // 3. 如果文件名为空，给默认名称
            if (fileName == null || fileName.isEmpty()) {
                return "downloaded_file";
            }

            // 4. 处理 URL 编码（如 %20 → 空格，%E6%96%87 → 文）
            return URLDecoder.decode(fileName, "UTF-8");

        } catch (Exception e) {
            // 解析失败时，使用最简单的截取方式
            String cleanUrl = url.split("\\?")[0];
            int index = cleanUrl.lastIndexOf('/');
            String fileName = index >= 0 ? cleanUrl.substring(index + 1) : "downloaded_file";
            try {
                return URLDecoder.decode(fileName, "UTF-8");
            } catch (Exception ex) {
                return fileName;
            }
        }
    }

    /**
     * 辅助方法：解码并提取文件名（处理可能包含路径的情况）
     */
    private static String decodeAndExtract(String encoded) throws java.io.UnsupportedEncodingException {
        String decoded = URLDecoder.decode(encoded, "UTF-8");
        // 如果解码后还包含路径，取最后一个 / 后的部分
        if (decoded.contains("/")) {
            decoded = decoded.substring(decoded.lastIndexOf('/') + 1);
        }
        return decoded;
    }
}