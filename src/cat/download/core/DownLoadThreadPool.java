package cat.download.core;

import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

import static cat.download.constant.Constant.QUEUE_SIZE;
import static cat.download.constant.Constant.THREAD_FACTORY_NAMEPREFIX;

public class DownLoadThreadPool {

    private final ThreadPoolExecutor downLoadExecutor;
    private final BlockingQueue<Runnable> workQueue = new LinkedBlockingQueue<>(QUEUE_SIZE);

    private static class DownLoadThreadFactory implements ThreadFactory{

        private final String namePrefix;
        private final AtomicInteger threadCounter;

        DownLoadThreadFactory() {
            namePrefix = THREAD_FACTORY_NAMEPREFIX;
            threadCounter = new AtomicInteger(1);
        }

        public

        @Override
        Thread newThread(Runnable r) {
            Thread thread = new Thread(r);
            thread.setName(namePrefix + threadCounter.getAndIncrement());

            return thread;
        }
    }

    public void execute(Runnable r) {
        downLoadExecutor.execute(r);
    }

    public DownLoadThreadPool() {
        this.downLoadExecutor = new ThreadPoolExecutor(100,
                110,
                40,
                TimeUnit.SECONDS,
                workQueue,
                new DownLoadThreadFactory(),
                new ThreadPoolExecutor.CallerRunsPolicy() );
    }

    public void shutdown() {
        downLoadExecutor.shutdown();
    }

}
