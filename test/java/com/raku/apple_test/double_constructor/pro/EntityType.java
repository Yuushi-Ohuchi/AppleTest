package com.raku.apple_test.double_constructor.pro;

/**
 * 学習用 EntityType。
 * Minecraft の EntityType + EntityFactory の最小概念を再現している。
 * <p>
 * ここで、EntityType<T extends AllEntity> とする必要はあるのでしょうか。
 * ただ単にEntityType extends AllEntity とするのではダメなのでしょうか。
 * <p>
 * EnittyType<T extends AllEntity> は「型の種類を受け取るため」で、
 * EntityType extends AllEntity は「継承の宣言」になってしまうので、別物です。
 * <p>
 * 1. T extends AllEntity は「型の制約」
 * public class EntityTyoe<T extends AllEntity>
 * <p>
 * これは、
 * ・Tという型の変数を使います。
 * ・そのT はAllEntity を継承した型だけにします。
 * という意味です。
 * つまり、
 * ・AppleAbstract ・Banana ・Onion ・Broccoli
 * のような「具体的な種類」を、後から差し込めるようにしています。
 * 差し込むときは、「AllEntity を継承したT」 として差し込まれます。
 * <p>
 * 2. EntityType extends AllEntity は「クラスの継承」
 * public class EntityType extends AllEntity
 * <p>
 * これは、ジェネリクスではなく、ただの継承です。
 * つまり意味は、
 * ・EntityType というクラス自身が、AllEntity を継承する
 * という意味になります。
 * <p>
 * でも、EntityType は「果物や野菜そのもの」ではなく、「果物や野菜をつくるための型」です。
 * なので、EntityType 自体をAllEntity にするのは役割が違います。
 * <p>
 * つまり、前者は「AllEntity を継承した食べ物を、さらに果物用や野菜用に箱を作れるようにするもの」ですが、
 * 後者は「箱そのものを果物にする」ということです。
 * この違いです。
 * <p>
 * まとめると、このクラスは、AllEntity を継承した食べ物を、果物や野菜などの別々の型に安全に分類して登録し、
 * 必要な時に生成できるようにするための ”仕組み” そのものです。
 */
public class EntityType<T extends AllEntity> {

    /** このコードの意味は、
        戻り値がT 型（T はAllEntity を継承した型） のオブジェクト
        引数は EntityType<? extends T> 型（T を継承した型の EntityType）と Level 型 ということです。
        つまり、このファクトリー（方法）は、特定の EntityType と Level を受け取って、その EntityType に対応する T 型のインスタンスを生成するためのものです。
        例えば、AppleAbstract を生成するためのファクトリーは、EntityType<? extends AllEntity> と Level を受け取って、
        AppleAbstract などのインスタンスを返すことになります。

        EntityFactory を内部 interface にしている理由:
        1) EntityType 専用の契約だと明確にするため。
        2) EntityType.EntityFactory という名前で文脈を固定できるため。
        3) 外部に同名 interface を増やさず、学習時の混乱を減らすため。
        */
    @FunctionalInterface
    public interface EntityFactory<T extends AllEntity> {
        T create(EntityType<? extends T> type, Level level); // AllEntity (T) を継承したオブジェクトの種類と、オブジェクトの生成場所
    }

    private final String id;
    private final EntityFactory<T> factory;

    /**
     * id を用いて オブジェクトごとに仕分けを行い、
     * factory を用いて オブジェクトの種類を決める。
     */
    protected EntityType(String id, EntityFactory<T> factory) {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("id is blank");
        }
        if (factory == null) {
            throw new IllegalArgumentException("factory is null");
        }
        this.id = id;
        this.factory = factory;
    }

    public String getId() {
        return id;
    }

    public T create(Level level) {
        // ここの this は「この create を呼ばれた EntityType 自身」を指す。
        return factory.create(this, level);
    }
}
/*
VegetableType.of("onion", Onion::new)
                 │          │
                 │          └── Onionを生成する方法
                 └───────────── 種類を識別する文字列

            ↓

VegetableCatalog.ONION
EntityTypeオブジェクトが完成

            ↓ create(level)

Onion::newが呼ばれる

            ↓

new Onion(VegetableCatalog.ONION, level)
          └──────── type ────────┘

 */