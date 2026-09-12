package com.raku.apple_test.non_constructor;

/**
 * コンストラクタを使わない場合のAppleクラスです。
 */
public class AppleNonConstructor {
    String color = "赤";
    int weight = 150;

    public void eat() {
        System.out.println("この" + color + "のリンゴの重さは" + weight + "g です。");
    }
}