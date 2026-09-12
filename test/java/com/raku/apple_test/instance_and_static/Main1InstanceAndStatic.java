package com.raku.apple_test.instance_and_static;

/**
 * static は、みんなで共有できる「黒板」のようなものです。
 * インスタンスフィールドは、オブジェクトごとに独立した「ノート」のようなものです。
 * <p>
 * 黒板の内容が変わったら、その内容をみんな一緒にノートに同じ内容として共有します。
 * また、みんながノートにそれぞれメモとして残したものは、自分用のメモとして書き残されます。
 */
public class Main1InstanceAndStatic {
    public static void main(String[] args) {
        // インスタンスを2つ作る
        AppleInstanceAndStatic apple1 = new AppleInstanceAndStatic();
        AppleInstanceAndStatic apple2 = new AppleInstanceAndStatic();

        // インスタンスフィールドはオブジェクトごとに独立
        apple1.instanceNum = 5;
        apple2.instanceNum = 10;

        System.out.println("apple1.instanceNum = " + apple1.instanceNum); // 5
        System.out.println("apple2.instanceNum = " + apple2.instanceNum); // 10

        // static フィールドはクラス全体で共有
        apple1.staticNum = 100;
        System.out.println("apple1.staticNum = " + apple1.staticNum); // 100
        System.out.println("apple2.staticNum = " + apple2.staticNum); // 100

        // 誰かがstatic フィールドの値を書き換えたら、みんなに共有される
        apple2.staticNum = 1000;
        System.out.println("apple1.staticNum = " + apple1.staticNum); // 1000
        System.out.println("apple2.staticNum = " + apple2.staticNum); // 1000

        // static フィールドはクラス全体で共有されるので、インスタンスを通してアクセスすることもできますが、クラス名から直接アクセスするのが一般的です。
        AppleInstanceAndStatic.staticNum = 300;
        System.out.println("apple1.staticNum, apple2.staticNum " + AppleInstanceAndStatic.staticNum); // 300
    }
}