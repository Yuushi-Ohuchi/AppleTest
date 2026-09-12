package com.raku.apple_test.abstract_apple;

/**
 * このAbstractApple くんは、りんごを作るのに、「りんごには重さがぜったいにある！」と教えてくれる、りんごの”お手本”のクラスだよ。
 * みんなにとって正しいリンゴを作るとき、このAbstractApple くんをお手本にしてりんごを作るといいよ。。
 */
public abstract class Abstract {
    private final int weight; // 共通フィールド

    public Abstract(int weight) {
        if (weight <= 0)
            throw new IllegalArgumentException("重さは正の数でなくてはいけません");
        this.weight = weight;
    }

    public int getWeight() { //具体メソッド
        return weight;
    }

    public abstract void eat(); // 抽象メソッド（りんごのお手本のうごき）。「りんごははかならず食べることができる！」という約束をしてもらうよ。

    public String describe(){
        return "重さ:" + weight + "g";
    } // AbstactApple くんをおてほんにしたリンゴは、みんなに「重さ」を教えてあげることができるよ。
}
