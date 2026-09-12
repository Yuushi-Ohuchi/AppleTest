package com.raku.apple_test.double_constructor.pro;

import com.raku.apple_test.all_argument.enum_color.AppleEnumColor;
import com.raku.apple_test.double_constructor.pro.food.fruit.FruitCatalog;
import com.raku.apple_test.double_constructor.pro.food.fruit.FruitType;
import com.raku.apple_test.double_constructor.pro.food.fruit.fruits.Apple;
import com.raku.apple_test.double_constructor.pro.food.fruit.fruits.Banana;
import com.raku.apple_test.double_constructor.pro.food.vegetable.VegetableCatalog;
import com.raku.apple_test.double_constructor.pro.food.vegetable.vegetables.Broccoli;
import com.raku.apple_test.double_constructor.pro.food.vegetable.vegetables.Onion;

import java.util.ArrayList;
import java.util.List;

/**
 * このクラスは、Minecraft を起動するような、疑似的クラスと思って思ってください。
 * このpro というパッケージにあるクラスで、コンストラクタの変数の意味について以下に示しておきます。
 * <p></>
 * id は登録名です。例：apple , banana
 * level はエンティティの生成場所を示します。例：果樹園、畑
 * type はそのエンティティの型を示します。例：FruitType<AppleAbstract>
 * factory はエンティティの生成方法そのものを示します。例；AppleAbstract::new
 */

public class Main {

    // 1) EntityType 側の factory 経由で生成（EntityType<? extends X>, Level を使用）
    static Apple AppleGreen = FruitCatalog.APPLE.create(Level.ORCHARD);

    // 2) 便利コンストラクタ経由で生成（this(...) で必須コンストラクタに委譲）
    static Apple AppleRed = new Apple(Level.ORCHARD, AppleEnumColor.RED, 14); // FruitCatalog はすでに元のコンストラクタに代入済み

    static Banana BananaBlue = FruitCatalog.BANANA.create(Level.ORCHARD);
    static Banana BananaYellow = new Banana(Level.ORCHARD, "黄色", 15);

    static Onion OnionWhite = new Onion(Level.FIELD, "エシャロット", "白", 200);
    static Broccoli BroccoliGreen = new Broccoli(Level.FIELD, "鮮やか", "緑", "中", 100);

    static Onion OnionPurple = VegetableCatalog.ONION.create(Level.ORCHARD);
    static Broccoli BroccoliWhite = VegetableCatalog.BROCCOLI.create(Level.FIELD);

    static List<AllEntity> entities = new ArrayList<>();

    public static void main(String[] args) {
        AppleGreen.setColor(AppleEnumColor.GREEN);
        AppleGreen.setSugarBrix(12);


        System.out.println(AppleGreen.describe());
        System.out.println(AppleRed.describe());

        BananaBlue.setColor("青");
        BananaBlue.setSugarBrix(12);
        BananaBlue.setKcal(100);

        System.out.println(BananaBlue.describe());
        System.out.println(BananaYellow.describe());

        OnionPurple.setColor("紫");
        OnionPurple.setWeight(150);
        OnionPurple.setKind("チャイル");

        BroccoliWhite.setColor("白");
        BroccoliWhite.setWeight(150);
        BroccoliWhite.setVividness("とても鮮やか");


        System.out.println(OnionWhite.describe());
        System.out.println(BroccoliGreen.describe());

        System.out.println(OnionWhite.getType().getId());
        System.out.println(OnionWhite.getLevel().name());

        System.out.println(FruitCatalog.APPLE.isGrowsOnTree());
        System.out.println(FruitCatalog.BANANA.isGrowsOnTree());
        System.out.println(VegetableCatalog.ONION.isGrowsUnderground());
        System.out.println(VegetableCatalog.BROCCOLI.isGrowsUnderground());

        entities.add(AppleGreen);
        entities.add(AppleRed);
        entities.add(BananaBlue);
        entities.add(BananaYellow);
        entities.add(OnionWhite);
        entities.add(OnionPurple);
        entities.add(BroccoliGreen);

        List<AllEntity> orchardEntities = entities.stream()
                .filter(entity -> entity.getLevel().equals(Level.ORCHARD))
                .toList();

        List<AllEntity> orchardFruits = entities.stream()
                .filter(entity -> entity.getLevel().equals(Level.ORCHARD))
                .filter(entity -> entity.getType() instanceof FruitType<?>)
                .toList();

        System.out.println(orchardEntities.stream().map(x -> x.getType().getId()).toList());
        System.out.println(orchardFruits.stream().map(x -> x.getType().getId()).toList());

        main2();
    }

    public static void main2() {
        System.out.println("\n\n\n\n\n\n\n--- main2 ---");
        // ここで、var について学ぶ。
        // var は、式の右辺で変数の型を推論するためのキーワードです。
        // Onion onion = VegetableCatalog.ONION.create(Level.ORCHARD); <- これと以下のコードは一緒です。
        var onion = VegetableCatalog.ONION.create(Level.ORCHARD);
        System.out.println(onion.describe());
    }
}