package com.dualexec.gitbot.state.scheduler;
import java.util.concurrent.*;

public class ThreadPoolExecutorTest {

    public static void main(String[] args) throws InterruptedException {
        int corePoolSize = 2;
        int maxPoolSize = 5;
        int keepAliveSeconds = 10;

        ThreadPoolExecutor executor = new ThreadPoolExecutor(
                corePoolSize,
                maxPoolSize,
                keepAliveSeconds, TimeUnit.SECONDS,
                new SynchronousQueue<>()
        );
        executor.allowCoreThreadTimeOut(true);

        for (int i = 1; i <= 10; i++) {
            final int taskId = i;
            executor.submit(() -> {
                try {
                    System.out.println("Task " + taskId + " is running on thread " + Thread.currentThread().getName());
                    Thread.sleep(3000); // Simulate work
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            });
            System.out.println("After submitting task " + taskId + ": Active Threads = " + executor.getActiveCount());
        }

        executor.shutdown();
        executor.awaitTermination(1, TimeUnit.MINUTES);
    }
}
