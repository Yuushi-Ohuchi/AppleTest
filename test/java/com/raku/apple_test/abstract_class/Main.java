package com.raku.apple_test.abstract_class;

import com.raku.apple_test.abstract_apple.Abstract;

public class Main {
    public static void main(String[] args){
        Abstract a;

        a = new AppleAbstract(150, "甘い");
        a.eat();
        System.out.println(a.describe());
    }
}