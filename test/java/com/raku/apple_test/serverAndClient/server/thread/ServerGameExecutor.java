package com.raku.apple_test.serverAndClient.server.thread;

import java.util.Objects;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;

public class ServerGameExecutor {
    private static final Queue<Runnable> tasks = new ConcurrentLinkedQueue<>();

    public static void enqueue(Runnable task) {
        tasks.add(Objects.requireNonNull(task, "task must not be null."));
    }

    public static void runPendingTasks(int maxTasks) {
        int executedTasks = 0;
        if (maxTasks < 0) throw new IllegalArgumentException("maxTasks must be greater than 0.");
        while (executedTasks < maxTasks) {
            Runnable task = tasks.poll();
            if (task == null) return;
            try {
                task.run();
            } catch (RuntimeException exception) {
                exception.printStackTrace();
            }

            executedTasks++;
        }
    }


}