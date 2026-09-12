package com.raku.apple_test.furtherFunctional.additionalType;

import com.raku.apple_test.double_constructor.pro.AllEntity;
import com.raku.apple_test.double_constructor.pro.Level;
import com.raku.apple_test.double_constructor.pro.food.vegetable.VegetableCatalog;
import com.raku.apple_test.double_constructor.pro.food.vegetable.vegetables.Onion;

import java.util.function.Function;

@SuppressWarnings("Convert2MethodRef")
public class Main2Function {
    static Function<AllEntity, Level> getLevel = entity ->
            entity.getLevel();
    static Function<Level, String> makeLocationMessage = level ->
            "This entity exists in: " + level.name();
    static Function<AllEntity, String> describeLocation = getLevel.andThen(makeLocationMessage);

    static Onion onion = VegetableCatalog.ONION.create(Level.FIELD);

    public static void main(String[] args) {
        System.out.println(describeLocation.apply(onion));
    }
}