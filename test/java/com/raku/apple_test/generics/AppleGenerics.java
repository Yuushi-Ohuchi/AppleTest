package com.raku.apple_test.generics;

public class AppleGenerics<T> {
    private final T value;

    public AppleGenerics(T value) {
        this.value = value;
    }

    public T getValue() {
        return value;
    }
}
