package com.raku.apple_test.double_constructor.pro.food.vegetable.vegetables;

import com.raku.apple_test.double_constructor.pro.AllEntity;
import com.raku.apple_test.double_constructor.pro.EntityType;
import com.raku.apple_test.double_constructor.pro.Level;
import com.raku.apple_test.double_constructor.pro.food.vegetable.VegetableCatalog;

import java.util.Objects;

@SuppressWarnings("unused")
public class Onion extends AllEntity {

    private String kind;
    private String color;
    private int weight;

    public Onion(EntityType<? extends AllEntity> type, Level level) {
        super(type, level);
        this.kind = "unknown";
        this.color = null;
        this.weight = 0;
    }

    public Onion(Level level, String kind, String color, int weight) {
        this(VegetableCatalog.ONION, level);
        this.kind = kind;
        this.color = color;
        this.weight = weight;
    }

    public String getKind() {
        return kind;
    }

    public void setKind(String kind) {
        if (Objects.isNull(kind) || kind.isBlank()) throw  new IllegalArgumentException("種類は何もなしにはできません。");
        this.kind = kind;
    }

    public void setColor(String color) {
        if (color == null) throw new IllegalArgumentException("color がAppleEnumColor のものではありません。");
        this.color = color;
    }

    public void setWeight(int weight) {
        this.weight = weight;
    }

    @Override
    public String describe() {
        return "Onion{" +
                "type=" + getType().getId() +
                ", level=" + getLevel().name() +
                ", color='" + color + '\'' +
                ", weight=" + weight +
                ", kind='" + kind + '\'' +
                '}';
    }
}
