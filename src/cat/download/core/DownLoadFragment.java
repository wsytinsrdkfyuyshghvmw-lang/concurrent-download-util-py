package cat.download.core;

import cat.download.util.LogUtils;

import java.util.concurrent.LinkedBlockingQueue;

public class DownLoadFragment {
    private LinkedBlockingQueue<Partition> partitions;
    private long totalFileSize;
    private int count;

    public DownLoadFragment(long totalFileSize, int count){
        this.totalFileSize = totalFileSize;
        this.count = count;
        long offset = totalFileSize / count;
        partitions = new LinkedBlockingQueue<>(count);
        long perStart = 0;
        for (int i = 0; i < count; ++i) {
            if (i == count - 1) {
                partitions.offer(new Partition(perStart, -1));
            } else {
                partitions.offer(new Partition(perStart,perStart + offset));
                perStart+=offset + 1L;
            }

        }

    }

    public LinkedBlockingQueue<Partition> getPartitions() {
        return partitions;
    }

    public void printPartitionInfos() {
        int index = 1;
        for (Partition p : partitions) {
            LogUtils.info("data{}->start:{},end:{}", index++, p.getStart(), p.getEnd());
        }
    }




    public static class Partition {
        private long start;
        private long end;

        public long getStart() {
            return start;
        }

        public long getEnd() {
            return end;
        }

        public Partition(long start, long end) {
            this.start = start;
            this.end = end;
        }
    }





}
