package com.raku.apple_test.double_constructor.pro.food.vegetable;

import com.raku.apple_test.double_constructor.pro.AllEntity;
import com.raku.apple_test.double_constructor.pro.EntityType;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;

public class VegetableType<T extends AllEntity> extends EntityType<T> {

    private final boolean growsUnderground;

    private VegetableType(String id, EntityFactory<T> factory, boolean growsUnderground) {
        super(id, factory);
        this.growsUnderground = growsUnderground;
    }

    @Contract("_, _ -> new")
    public static <T extends AllEntity> @NotNull VegetableType<T> of(String id, EntityFactory<T> factory) {
        return new VegetableType<>(id, factory, true);
    }

    public boolean isGrowsUnderground() {
        return growsUnderground;
    }
}