package com.raku.apple_test.generics;

public class MainGenerics {
    public static void main(String[] args) {

        AppleGenerics<String> color = new AppleGenerics<>("Apple");
        AppleGenerics<Integer> weight = new AppleGenerics<>(150);

        String savedColor = color.getValue();
        int savedWeight = weight.getValue();

        System.out.println("Color: " + savedColor);
        System.out.println("Weight: " + savedWeight);
    }
}
