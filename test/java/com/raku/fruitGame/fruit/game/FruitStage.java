package com.raku.fruitGame.fruit.game;

import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;

import java.util.Locale;

public enum FruitStage {
    EMPTY,
    UNRIPE,
    RIPE,
    PERFECT;

    @Contract("null -> fail")
    public static @NotNull FruitStage fromString(String text) {
        if (text == null) throw new IllegalArgumentException("成熟度はnullにできません。");

        String normalized = text.trim().toUpperCase(Locale.ROOT);
        for (FruitStage stage : values()) if (stage.name().equals(normalized)) return stage;
        throw new IllegalArgumentException("成熟度が不正です。値: " + text);
    }
}