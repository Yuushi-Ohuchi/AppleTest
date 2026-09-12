package com.raku.apple_test.interactive;


import com.raku.apple_test.all_argument.enum_color.AppleEnumColor;
import com.raku.fruit_test.FruitInterface;

public class AppleInteractive implements FruitInterface<AppleEnumColor> {
    //private String color; -> AppleColor クラスのenum を参照するのに変更
    private AppleEnumColor color;
    private long weight;
    private long ate;

    // コンストラクタ
    public AppleInteractive(AppleEnumColor color, int weight, int ate){
        setColor(color);
        setAte(ate);
        setWeight(weight);
    }

    //setter: 不正なら例外を投げる
    public void setColor(AppleEnumColor color){
        if (color == null){
            throw new IllegalArgumentException("色はnull にできません。");
        }
        this.color = color;
    }

    public void setAte(long ate){
        this.ate = ate;
    }

    // setter: 不正値なら例外を投げる
    public void setWeight(long weight) {
        if (weight < 0) {
            throw new IllegalArgumentException("重さは正の数でなければいけません"); // throw の利用例
        }
        this.weight = weight;
    }

    // int: 戻り値が整数
    public long getRemainingWeight() {
        return weight - ate; /* weight の値を減らすのではなく、 ate の値を増やして戻り値を減らしてく。*/
    }

    public long getAte(){
        return ate;
    }

    // String: 戻り値が文字列
    public String getColor() {
        return color.getLabel();
    }

}