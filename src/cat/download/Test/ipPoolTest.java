package cat.download.Test;

import cat.download.core.ProxyIpPool;

import static cat.download.constant.Constant.IP_API_KEY;

public class ipPoolTest {

    public void main(String[] args) {
        ProxyIpPool ipPool = new ProxyIpPool();

        ipPool.printProxyInfos();


    }

}
