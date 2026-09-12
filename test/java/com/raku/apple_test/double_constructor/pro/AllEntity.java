package com.raku.apple_test.double_constructor.pro;


/**
 * このクラスが始まりのクラス。
 * 果物でも、野菜でも、お肉でも、もしゲームで新たに食べ物を追加するときは
 * この抽象クラスを絶対に継承し、ゲームロジックにあてはまる動作を行うようにする。
 */
public abstract class AllEntity{
    // 自分がどの登録型(EntityType)から生成されたかを保持する。
    private final EntityType<? extends AllEntity> type;

    // 自分がどの世界(Level)に存在するかを保持する。
    private final Level level;

    // すべての食べ物エンティティは、生成時に type と level を必ず受け取る。
    protected AllEntity(EntityType<? extends AllEntity> type, Level level) {
        if (type == null) throw new IllegalArgumentException("type is null");
        if (level == null) throw new IllegalArgumentException("level is null");

        this.type = type;
        this.level = level;
    }

    // 生成元の登録型を返す。
    public EntityType<? extends AllEntity> getType() {
        return type;
    }

    // 所属している世界を返す。
    public Level getLevel() {
        return level;
    }

    // 各具体クラス(AppleAbstract/Bananaなど)が自己紹介文字列を実装する。
    public abstract String describe();
}