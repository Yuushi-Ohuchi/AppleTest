package com.raku.apple_test.non_constructor;

/** インスタンスする際にコンストラクタを使わない場合の例です。
**/
public class Main1NonConstructor {
    public static void main(String[] args){
        AppleNonConstructor Apple = new AppleNonConstructor();
        Apple.eat();
    }
}
