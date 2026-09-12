package com.raku.apple_test.queue;

import java.util.ArrayDeque;
import java.util.Queue;

public class QueueExample {
    public static void main(String[] args) {
        Queue<String> messages = new ArrayDeque<>();

        messages.offer("apple");
        messages.offer("banana");
        messages.offer("onion");

        System.out.println(messages.poll());
        System.out.println(messages.poll());
        System.out.println(messages.poll());
    }
}
