package cat.download.constant;

import java.io.File;

public class Constant {

    public static final String DEFAULT_PATH = getDesktopPath();

    /**
     * 获取当前用户的桌面路径
     */
    private static String getDesktopPath() {
        String os = System.getProperty("os.name").toLowerCase();
        String home = System.getProperty("user.home");
        String desktop;

        if (os.contains("win")) {
            // Windows: C:\Users\用户名\Desktop
            desktop = home + "\\Desktop";
        } else if (os.contains("mac")) {
            // macOS: /Users/用户名/Desktop
            desktop = home + "/Desktop";
        } else {
            // Linux/Unix: /home/用户名/Desktop 或 桌面
            desktop = home + "/Desktop";
            // 如果 Desktop 不存在，尝试 桌面
            File desktopFile = new File(desktop);
            if (!desktopFile.exists()) {
                desktop = home + "/桌面";
            }
        }

        // 确保末尾有分隔符
        if (!desktop.endsWith(File.separator)) {
            desktop += File.separator;
        }

        return desktop;
    };

    public static final int MB = 1024*1024;

    public static final int QUEUE_SIZE = 100;

    public static final String THREAD_FACTORY_NAMEPREFIX = "download-thread:";

    public static final int BUFFER_SIZE = 8192;

    public static final int PARTITION_COUNT = 25;

    public static final String USER_AGENT = "User-Agent";

    public static final String EDGE_18_WIN10 = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/64.0.3282.140 Safari/537.36 Edge/18.17763";

    public static final String IP_API_KEY = "http://api.66daili.com/?province=%E9%87%8D%E5%BA%86%E5%B8%82&protocol=HTTP&format=json";

    public static final String[][] PROXY_LIST = {
            // 原 SOCKS5 代理（已测试可用）
            {"113.250.190.81", "32735", "SOCKS5"},
            {"223.75.121.218", "12120", "SOCKS5"},
            {"120.27.137.221", "26839", "SOCKS5"},
            {"218.95.39.26", "59999", "SOCKS5"},
            {"114.67.91.181", "59999", "SOCKS5"},
            {"122.114.0.59", "18139", "SOCKS5"},
            {"118.145.141.251", "44036", "SOCKS5"},
            {"139.196.214.238", "3128", "SOCKS5"},
            {"112.16.79.24", "65522", "SOCKS5"},
            {"112.74.165.243", "1011", "SOCKS5"},
            {"111.29.38.32", "2022", "SOCKS5"},
            {"223.111.182.16", "1552", "SOCKS5"},
            {"61.155.141.93", "59999", "SOCKS5"},
            {"115.29.140.201", "8080", "SOCKS5"},
            {"47.113.221.120", "8080", "SOCKS5"},
            {"120.133.82.62", "44168", "SOCKS5"},
            {"8.134.136.224", "8080", "SOCKS5"},
            {"116.176.19.237", "12200", "SOCKS5"},
            {"113.141.90.77", "24596", "SOCKS5"},
            {"36.133.69.144", "9004", "SOCKS5"},
            {"117.88.244.241", "54919", "SOCKS5"},
            {"123.57.1.16", "8029", "SOCKS5"},
            {"59.58.135.98", "21080", "SOCKS5"},
            {"218.78.132.204", "15362", "SOCKS5"},
            {"36.33.1.106", "37645", "SOCKS5"},
            {"223.113.241.216", "59999", "SOCKS5"},
            {"223.99.197.190", "11012", "SOCKS5"},
            {"39.104.89.111", "8058", "SOCKS5"},
    };


}
