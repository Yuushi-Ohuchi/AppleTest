package com.raku.apple_test;

public class Main {
    public static void main(String[] args) {
        Weapon a = new Weapon("Sword", 100);
        Weapon b = a;
        Weapon c = new Weapon("Sword", 100);

        b.damage = 40;

        System.out.println(a.damage);
        System.out.println(a == b);
        System.out.println(a == c);
    }
}