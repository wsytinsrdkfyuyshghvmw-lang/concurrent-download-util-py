package cat.download.core;

import cat.download.util.LogUtils;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.InetSocketAddress;
import java.net.Proxy;
import java.net.URL;
import java.util.List;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.atomic.AtomicInteger;

import static cat.download.constant.Constant.PROXY_LIST;


public class ProxyIpPool {

    private final LinkedBlockingQueue<ProxyInfo> ipQueue;
    private final int capacity;
    private final String resource; //可以是url
    private final String[][] proxyList = PROXY_LIST;

    public void printProxyInfos() {
        for (ProxyInfo p : ipQueue) {
            LogUtils.info(p.toString());
        }
    }

    public ProxyIpPool() {
        this.capacity = 100;
        this.resource = null;
        this.ipQueue = new LinkedBlockingQueue<>(capacity);
        loadFromArray();
    }


    public ProxyIpPool(int capacity, String resource) {
        this.capacity = capacity;
        this.resource = resource;
        this.ipQueue = new LinkedBlockingQueue<>(capacity);
        loadFromResource();
    }

    private void loadFromResource() {
        if (resource == null || resource.isEmpty()) return;

        // 判断是否是 URL（以 http:// 或 https:// 开头）
        if (resource.startsWith("http://") || resource.startsWith("https://")) {
            loadFromUrl(resource);
        }
    }

    public ProxyInfo getProxy() {
        if (ipQueue.isEmpty()) return null;

        ProxyInfo proxy = ipQueue.poll();

        if (!proxy.isAvailable()) {
            return null;
        }

        return proxy;
    }

    public void markFailed(ProxyInfo proxy) {
        if (proxy == null) return;
        proxy.incrementFailCount();
        if (proxy.getFailCount() >= 3) {
            proxy.setAvailable(false);
        }
        if (proxy.isAvailable()) {
            ipQueue.offer(proxy);
        }
    }



    public void markSuccess(ProxyInfo proxy) {
        if (proxy == null) return;
        proxy.resetFailCount();
        proxy.setAvailable(true);
        ipQueue.offer(proxy);
    }

    /**
     * 从常量数组加载代理（本地数据）
     */
    private void loadFromArray() {
        if (proxyList == null || proxyList.length == 0) {
            System.out.println("本地代理数组为空");
            return;
        }

        int count = 0;
        for (String[] p : proxyList) {
            if (p.length < 2) continue;
            try {
                String ip = p[0].trim();
                int port = Integer.parseInt(p[1].trim());
                ProxyInfo proxy = new ProxyInfo(ip, port);
                if (ipQueue.offer(proxy)) {
                    count++;
                }
            } catch (NumberFormatException ignored) {
                System.err.println("端口解析失败: " + p[1]);
            }
        }
        System.out.println("从本地数组加载 " + count + " 个代理");
    }

    private void loadFromUrl(String urlStr) {
        try {
            System.out.println("正在从远程拉取代理: " + urlStr);

            URL url = new URL(urlStr);
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("GET");
            conn.setConnectTimeout(10000);
            conn.setReadTimeout(10000);
            conn.setRequestProperty("User-Agent", "Mozilla/5.0");

            int code = conn.getResponseCode();
            System.out.println("HTTP 状态码: " + code);

            if (code != 200) {
                System.err.println("拉取代理失败，HTTP状态码: " + code);
                return;
            }

            StringBuilder response = new StringBuilder();
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(conn.getInputStream(), "UTF-8"))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    response.append(line);
                }
            }

            String jsonStr = response.toString();
            System.out.println("原始返回: " + jsonStr);

            if (jsonStr == null || jsonStr.trim().isEmpty()) {
                System.err.println("返回内容为空");
                return;
            }

            // 检查 code 是否为 0（兼容有空格的情况）
            if (!jsonStr.contains("\"code\":0") && !jsonStr.contains("\"code\": 0")) {
                System.err.println("API 返回错误，code 不为 0");
                return;
            }

            // 找到 "data" 字段的位置
            int dataKeyIndex = jsonStr.indexOf("\"data\"");
            if (dataKeyIndex == -1) {
                System.err.println("未找到 data 字段");
                return;
            }

            // 从 data 字段位置开始，找到第一个 '[' 字符
            int bracketStart = -1;
            for (int i = dataKeyIndex; i < jsonStr.length(); i++) {
                char c = jsonStr.charAt(i);
                if (c == '[') {
                    bracketStart = i;
                    break;
                }
            }

            if (bracketStart == -1) {
                System.err.println("未找到 data 数组");
                return;
            }

            int bracketEnd = findMatchingBracket(jsonStr, bracketStart);
            if (bracketEnd == -1) {
                System.err.println("data 数组格式错误");
                return;
            }

            String dataArrayStr = jsonStr.substring(bracketStart + 1, bracketEnd);
            System.out.println("data 数组内容: " + dataArrayStr);

            // 按 } 分割每个代理对象
            String[] items = dataArrayStr.split("\\},");
            int count = 0;

            for (String item : items) {
                String cleanItem = item.trim();
                if (!cleanItem.startsWith("{")) {
                    cleanItem = "{" + cleanItem;
                }
                if (!cleanItem.endsWith("}")) {
                    cleanItem = cleanItem + "}";
                }

                String ip = extractValue(cleanItem, "ip");
                String portStr = extractValue(cleanItem, "port");

                if (ip != null && portStr != null) {
                    try {
                        int port = Integer.parseInt(portStr);
                        System.out.println("解析到代理: " + ip + ":" + port);
                        ProxyInfo proxy = new ProxyInfo(ip, port);
                        if (ipQueue.offer(proxy)) {
                            count++;
                        }
                    } catch (NumberFormatException ignored) {
                        System.err.println("端口解析失败: " + portStr);
                    }
                }
            }

            System.out.println("成功拉取 " + count + " 个代理");
            conn.disconnect();

        } catch (Exception e) {
            System.err.println("从 URL 加载代理失败: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private int findMatchingBracket(String str, int start) {
        int depth = 0;
        for (int i = start; i < str.length(); i++) {
            char c = str.charAt(i);
            if (c == '[') depth++;
            else if (c == ']') {
                depth--;
                if (depth == 0) return i;
            }
        }
        return -1;
    }

    /**
     * 从 JSON 片段中提取指定字段的值
     */
    private String extractValue(String json, String key) {
        String pattern = "\"" + key + "\":";
        int start = json.indexOf(pattern);
        if (start == -1) return null;

        start += pattern.length();

        // 跳过空格
        while (start < json.length() && json.charAt(start) == ' ') {
            start++;
        }

        char firstChar = json.charAt(start);
        if (firstChar == '"') {
            // 字符串类型：找下一个引号
            int end = json.indexOf('"', start + 1);
            if (end == -1) return null;
            return json.substring(start + 1, end);
        } else {
            // 数字类型：找逗号或 } 或 ]
            int end = start;
            while (end < json.length()) {
                char c = json.charAt(end);
                if (c == ',' || c == '}' || c == ']') break;
                end++;
            }
            return json.substring(start, end).trim();
        }
    }
    public int size() {
        return ipQueue.size();
    }

    public boolean isEmpty() {
        return ipQueue.isEmpty();
    }




    public static class ProxyInfo {
        private final String ip;
        private final int port;
        private volatile boolean available;
        private AtomicInteger failCount;

        public ProxyInfo(String ip, int port) {
            this.ip = ip;
            this.port = port;
            this.available = true;
            this.failCount = new AtomicInteger(0);
        }

        public String getIp() { return ip; }
        public int getPort() { return port; }
        public boolean isAvailable() { return available; }
        public void setAvailable(boolean available) { this.available = available; }
        public int getFailCount() { return failCount.get(); }
        public void incrementFailCount() { this.failCount.addAndGet(1); }
        public void resetFailCount() { this.failCount.set(0); }

        public Proxy toJavaProxy() {
            return new Proxy(Proxy.Type.HTTP, new InetSocketAddress(ip, port));
        }

        @Override
        public String toString() {
            return ip + ":" + port + (available ? " [可用]" : " [失效]");
        }

    }
}
