package cat.download;


import cat.download.core.DownLoadUtils;


import java.util.Scanner;


public class Main {
    public static void main(String[] args) throws InterruptedException {
        String url = null;
        String pathPre = null;
        for(; ;) {
            System.out.println("请输入下载地址");
            Scanner scanner = new Scanner(System.in);
            url = scanner.next();

            System.out.println("请输入下载路径, no为默认");
            pathPre = scanner.next();

            break;
        }


        DownLoadUtils.partitionDownLoad(url, pathPre);




    }
}
