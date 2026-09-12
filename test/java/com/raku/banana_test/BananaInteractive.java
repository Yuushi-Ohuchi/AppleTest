package com.raku.banana_test;

import com.raku.fruit_test.FruitInterface;

public class BananaInteractive implements FruitInterface<BananaEnumColor> {
    private BananaEnumColor color;
    private long weight;
    private long ate;

    public BananaInteractive(BananaEnumColor color, long weight, long ate){
        setColor(color);
        setAte(ate);
        setWeight(weight);
    }

    public void setColor(BananaEnumColor color){
        if (color == null){
            throw new IllegalArgumentException("色はnull にできません。");
        }
        this.color = color;
    }

    public void setAte(long ate){
        this.ate = ate;
    }

    public void setWeight(long weight) {
        if (weight < 0) {
            throw new IllegalArgumentException("重さは正の数でなければいけません");
        }
        this.weight = weight;
    }

    public long getRemainingWeight() {
        return weight - ate;
    }

    public long getAte(){
        return ate;
    }

    public String getColor() {
        return color.getLabel();
    }

}
