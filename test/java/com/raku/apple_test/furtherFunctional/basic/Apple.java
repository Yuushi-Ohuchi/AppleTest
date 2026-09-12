package com.raku.apple_test.furtherFunctional.basic;

public class Apple {
    private final String name;
    private final String color;
    private final int id;
    private double weight;

    public Apple(String name, String color, int id) {
        this.name = name;
        this.id = id;
        this.color = color;
        this.weight = 1000D;
    }

    public Apple() {
        this.name = "Supplied AppleAbstract";
        this.color = "red";
        this.id = 0;
        this.weight = 1000D;
    }

    public String getName() {
        return name;
    }

    public String getColor() {
        return color;
    }

    public int getId() {
        return id;
    }

    public double getWeight() {
        return weight;
    }

    public void eaten(double amount) {
        this.weight -= amount;
    }
}
