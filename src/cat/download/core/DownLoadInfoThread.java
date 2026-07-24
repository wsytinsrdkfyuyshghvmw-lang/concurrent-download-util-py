package cat.download.core;

import cat.download.constant.Constant;
import cat.download.util.LogUtils;

import java.util.concurrent.atomic.AtomicLong;

import static cat.download.constant.Constant.MB;

public class DownLoadInfoThread implements Runnable{

    private long totalFileSize;

    private volatile double preFileSize;

    private long lastTime;

    private volatile double curFileSize;

    private String speed;



    public DownLoadInfoThread(Long totalFileSize) {
        this.totalFileSize = totalFileSize;
        this.speed = "0";
    }

    public double getCurFileSize() {
        return curFileSize;
    }

    public void setCurFileSize(double curFileSize) {
        this.curFileSize = curFileSize;
    }

    @Override
    public void run() {
        String FileSize = String.format(String.valueOf(totalFileSize/ Constant.MB));
        long now = System.currentTimeMillis();
        if (now - lastTime>=1000) {
            speed = String.format("%.1f", (curFileSize - preFileSize)/MB);

            preFileSize = curFileSize;

            lastTime = now;

        }

        String endFilSize = String.format("%.1f", curFileSize/MB);



        LogUtils.notOneLineInfo("\r已完成:{}MB,当前下载速度:{}MB/s,总文件大小:{}MB", endFilSize, speed, FileSize);


    }






}
