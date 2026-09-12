package com.raku.fruitGame.fruit.game;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;

public enum FruitSpecies {
    APPLE("apple", "りんご", "赤"),
    BANANA("banana", "ばなな", "黄"),
    ORANGE("orange", "おれんじ", "橙"),
    GRAPE("grape", "ぶどう", "紫");

    private final String baseName;
    private final String japaneseName;
    private final String ripeColor;

    FruitSpecies(String baseName, String japaneseName, String ripeColor) {
        this.baseName = baseName;
        this.japaneseName = japaneseName;
        this.ripeColor = ripeColor;
    }

    public String getBaseName() {
        return baseName;
    }

    public String getJapaneseName() {
        return japaneseName;
    }

    public String getRipeColor() {
        return ripeColor;
    }

    public boolean supportsPerfect() {
        return this == BANANA || this == ORANGE;
    }

    public @NotNull String iconPathFor(@NotNull FruitStage stage) {
        return switch (stage) {
            case UNRIPE -> "assets/fruitGame/textures/fruits/unripe_" + baseName + ".png";
            case RIPE -> "assets/fruitGame/textures/fruits/ripe_" + baseName + ".png";
            case PERFECT -> supportsPerfect()
                    ? "assets/fruitGame/textures/fruits/perfect_ripe_" + baseName + ".png"
                    : "assets/fruitGame/textures/fruits/ripe_" + baseName + ".png";
            case EMPTY -> "assets/fruitGame/textures/fruits/ripe_apple.png";
        };
    }

    public static @Nullable FruitSpecies fromName(
            @Nullable String name
    ) {
        if (name == null) return null;
        String key = name.toLowerCase(Locale.ROOT);

        if (key.contains("banana") || key.contains("ばなな")) return FruitSpecies.BANANA;
        if (key.contains("orange") || key.contains("おれんじ") || key.contains("オレンジ")) return FruitSpecies.ORANGE;
        if (key.contains("grape") || key.contains("ぶどう") || key.contains("ブドウ")) return FruitSpecies.GRAPE;
        if (key.contains("apple") || key.contains("りんご") || key.contains("リンゴ")) return FruitSpecies.APPLE;

        return null;
    }
}

