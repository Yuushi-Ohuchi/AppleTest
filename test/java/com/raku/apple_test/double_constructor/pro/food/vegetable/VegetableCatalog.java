package com.raku.apple_test.double_constructor.pro.food.vegetable;

import com.raku.apple_test.double_constructor.pro.food.vegetable.vegetables.Broccoli;
import com.raku.apple_test.double_constructor.pro.food.vegetable.vegetables.Onion;

@SuppressWarnings("Convert2MethodRef")
public final class VegetableCatalog {
    private VegetableCatalog() {}

    public static final VegetableType<Onion> ONION =
            VegetableType.of("onion", (type, level) -> new Onion(type, level));

    public static final VegetableType<Broccoli> BROCCOLI =
            VegetableType.of("broccoli", (type, level) ->  new Broccoli(type, level));
}
