package cat.download.Test;

import cat.download.core.ProxyIpPool;
import cat.download.util.HttpUtils;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

public class TestProxyPool {
    
    public static void main(String[] args) {
        System.out.println("========== 测试代理池 ==========");
        
        // 1. 创建代理池（从数组加载）
        ProxyIpPool pool = new ProxyIpPool();
        System.out.println("从数组加载代理数: " + pool.size());
        System.out.println();
        
        // 2. 测试所有代理
        List<ProxyIpPool.ProxyInfo> allProxies = getAllProxies(pool);
        
        List<ProxyIpPool.ProxyInfo> usable = new ArrayList<>();
        List<ProxyIpPool.ProxyInfo> failed = new ArrayList<>();
        
        System.out.println("开始测试 " + allProxies.size() + " 个代理...");
        System.out.println();
        
        for (ProxyIpPool.ProxyInfo proxy : allProxies) {
            boolean ok = testProxy(proxy);
            if (ok) {
                usable.add(proxy);
                System.out.println("✅ " + proxy.getIp() + ":" + proxy.getPort());
            } else {
                failed.add(proxy);
                System.out.println("❌ " + proxy.getIp() + ":" + proxy.getPort());
            }
        }
        
        System.out.println();
        System.out.println("========== 结果 ==========");
        System.out.println("可用: " + usable.size() + "/" + allProxies.size());
        
        if (!usable.isEmpty()) {
            System.out.println();
            System.out.println("可用的代理：");
            for (int i = 0; i < usable.size(); i++) {
                ProxyIpPool.ProxyInfo p = usable.get(i);
                System.out.println("  " + (i + 1) + ". " + p.getIp() + ":" + p.getPort());
            }
        } else {
            System.out.println("⚠️ 没有可用代理，请直连下载");
        }
    }
    
    /**
     * 从代理池取出所有代理
     */
    private static List<ProxyIpPool.ProxyInfo> getAllProxies(ProxyIpPool pool) {
        List<ProxyIpPool.ProxyInfo> list = new ArrayList<>();
        ProxyIpPool.ProxyInfo p;
        while ((p = pool.getProxy()) != null) {
            list.add(p);
        }
        // 放回池子
        for (ProxyIpPool.ProxyInfo proxy : list) {
            pool.markSuccess(proxy);
        }
        return list;
    }
    
    /**
     * 测试单个代理
     */
    private static boolean testProxy(ProxyIpPool.ProxyInfo proxy) {
        String testUrl = "https://www.baidu.com/img/PCtm_d9c8750bed0b3c7d089fa7d55720d6cf.png";
        
        try {
            HttpUtils.DownLoadResponse response = HttpUtils.getHttpClientWithRange(
                testUrl,
                0,
                1024 * 10,  // 只下 10KB
                proxy.getIp(),
                proxy.getPort()
            );
            
            try (InputStream is = response.getInputStream()) {
                byte[] buffer = new byte[8192];
                long total = 0;
                while (total < 1024 * 10) {
                    int n = is.read(buffer);
                    if (n == -1) break;
                    total += n;
                }
            }
            return true;
        } catch (Exception e) {
            return false;
        }
    }
}