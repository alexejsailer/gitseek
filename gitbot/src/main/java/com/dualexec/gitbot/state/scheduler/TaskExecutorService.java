package com.dualexec.gitbot.state.scheduler;

import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.*;

@Service
public class TaskExecutorService {

    @Value("${blacklist.output.path:/tmp/blacklist.txt}")
    private String externalBlacklistPathString;

    @Value("${task.executor.corePoolSize:2}")
    private int corePoolSize;

    @Value("${task.executor.maxPoolSize:10}")
    private int maxPoolSize;

    @Value("${task.executor.keepAliveSeconds:60}")
    private int keepAliveSeconds;

    private final String resourceBlacklistFile = "/blacklist.txt";
    private final Set<String> blacklistedIds = Collections.synchronizedSet(new HashSet<>());
    private ThreadPoolExecutor executor;
    private final long thresholdMillis = 5000; // e.g., 5 seconds

    private Path externalBlacklistPath;

    @PostConstruct
    public void init() throws IOException {
        externalBlacklistPath = Paths.get(externalBlacklistPathString);

        executor = new ThreadPoolExecutor(
                corePoolSize,
                maxPoolSize,
                keepAliveSeconds, TimeUnit.SECONDS,
                new SynchronousQueue<>() // No internal queue, tasks trigger new threads up to max
        );
        executor.allowCoreThreadTimeOut(true); // Allow core threads to timeout if needed

        // Load from external blacklist if it exists
        if (Files.exists(externalBlacklistPath)) {
            blacklistedIds.addAll(Files.readAllLines(externalBlacklistPath));
        } else {
            // Otherwise load from resources
            try (InputStream inputStream = getClass().getResourceAsStream(resourceBlacklistFile)) {
                if (inputStream != null) {
                    try (BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream))) {
                        String line;
                        while ((line = reader.readLine()) != null) {
                            blacklistedIds.add(line.trim());
                        }
                    }
                } else {
                    System.out.println("No initial blacklist found in resources.");
                }
            }
        }
    }

    public <T> Future<T> submitTask(Callable<T> task, String taskId) {
        if (blacklistedIds.contains(taskId)) {
            System.out.println("Skipping task with ID: " + taskId + " (previously too slow)");
            return CompletableFuture.completedFuture(null);
        }

        return executor.submit(() -> {
            long start = System.currentTimeMillis();
            try {
                return task.call();
            } finally {
                long duration = System.currentTimeMillis() - start;
                if (duration > thresholdMillis) {
                    System.out.println("Task " + taskId + " took too long: " + duration + "ms. Blacklisting.");
                    blacklist(taskId);
                }
            }
        });
    }

    public Future<?> submitTask(Runnable task, String taskId) {
        return submitTask(Executors.callable(task, null), taskId);
    }

    private synchronized void blacklist(String taskId) {
        if (blacklistedIds.add(taskId)) {
            try {
                Files.write(externalBlacklistPath, (taskId + System.lineSeparator()).getBytes(), java.nio.file.StandardOpenOption.CREATE, java.nio.file.StandardOpenOption.APPEND);
            } catch (IOException e) {
                throw new RuntimeException("Failed to write blacklist", e);
            }
        }
    }
}
