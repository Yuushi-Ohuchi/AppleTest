package com.raku.fruitGame.fruit.game;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.awt.*;
import java.util.Collections;
import java.util.List;

/**
 * プレイヤー描画と移動更新を担当します。
 */
@SuppressWarnings("JavadocBlankLines")
public class Player {
    private static final String WALK_RIGHT_0 = "assets/fruitGame/textures/human/walking_right.png";
    private static final String WALK_RIGHT_1 = "assets/fruitGame/textures/human/walking_right2.png";
    private static final String WALK_LEFT_0 = "assets/fruitGame/textures/human/walking_left.png";
    private static final String WALK_LEFT_1 = "assets/fruitGame/textures/human/walking_left2.png";
    private static final String FRONT = "assets/fruitGame/textures/human/facing_or_walking_front.png";
    private static final String BACK = "assets/fruitGame/textures/human/facing_or_walking_behind.png";
    private static final String IDLE_RIGHT = "assets/fruitGame/textures/human/facing_or_walking_right.png";
    private static final String IDLE_LEFT = "assets/fruitGame/textures/human/facing_or_walking_left.png";

    // 800x600の画面で1秒に80px移動する設定。
    private static final double SPEED_PX_PER_SEC = 80.0D;
    // 左右アニメの切り替え周期（0.5秒）。
    private static final long WALK_FRAME_INTERVAL_MS = 500L;
    // プレイヤー表示サイズの倍率。
    private static final double PLAYER_SCALE = 0.65D;
    private static final int MAX_HUNGER = 100;
    private static final int MIN_HUNGER = 0;
    private static final double HUNGER_DECAY_PER_SEC = 0.2D;
    private static final double STARVING_SPEED_MULTIPLIER = 0.55D;

    private final Image @NotNull [] walkRightFrames;
    private final Image @NotNull [] walkLeftFrames;
    private final Image frontFrame;
    private final Image backFrame;
    private final Image idleRightFrame;
    private final Image idleLeftFrame;
    private @NotNull List<Rectangle> blockedAreas = Collections.emptyList();

    private double x = -1;
    private double y = -1;
    private int lastDrawW;
    private int lastDrawH;

    private @Nullable FruitState heldFruit;
    private double hunger = MAX_HUNGER;

    private int frameIndex;
    private long lastFrameSwitchAt;
    private long lastUpdateAt;

    private boolean moveLeft;
    private boolean moveRight;
    private boolean moveUp;
    private boolean moveDown;

    private @NotNull Direction facing = Direction.RIGHT;

    private enum Direction {
        LEFT,
        RIGHT,
        UP,
        DOWN
    }

    public Player() {
        this.walkRightFrames = new Image[] {
                AssetImageLoader.load(WALK_RIGHT_0),
                AssetImageLoader.load(WALK_RIGHT_1)
        };
        this.walkLeftFrames = new Image[] {
                AssetImageLoader.load(WALK_LEFT_0),
                AssetImageLoader.load(WALK_LEFT_1)
        };
        this.frontFrame = AssetImageLoader.load(FRONT);
        this.backFrame = AssetImageLoader.load(BACK);
        this.idleRightFrame = AssetImageLoader.load(IDLE_RIGHT);
        this.idleLeftFrame = AssetImageLoader.load(IDLE_LEFT);
        this.lastFrameSwitchAt = 0L;
        this.lastUpdateAt = 0L;
    }

    public void setMoveLeft(boolean value) {
        this.moveLeft = value;
    }

    public void setMoveRight(boolean value) {
        this.moveRight = value;
    }

    public void setMoveUp(boolean value) {
        this.moveUp = value;
    }

    public void setMoveDown(boolean value) {
        this.moveDown = value;
    }

    public void setBlockedAreas(@Nullable List<Rectangle> blockedAreas) {
        this.blockedAreas = blockedAreas == null ? Collections.emptyList() : blockedAreas;
    }

    public @NotNull Rectangle getBounds() {
        return new Rectangle((int) Math.round(x), (int) Math.round(y), Math.max(1, lastDrawW), Math.max(1, lastDrawH));
    }

    public boolean hasHeldItem() {
        return heldFruit != null;
    }

    public @Nullable String getHeldItemName() {
        return heldFruit == null ? null : heldFruit.name();
    }

    public void setHeldFruit(@Nullable FruitState fruit) {
        this.heldFruit = fruit;
    }

    public @Nullable FruitState getHeldFruit() {
        return heldFruit;
    }

    public void clearHeldItem() {
        this.heldFruit = null;
    }

    public void resetStatusForNewStart() {
        hunger = MAX_HUNGER;
        lastUpdateAt = 0L;
        lastFrameSwitchAt = 0L;
        frameIndex = 0;
    }

    public int getHunger() {
        return (int) Math.round(clamp(hunger, MIN_HUNGER, MAX_HUNGER));
    }

    public boolean isStarving() {
        return getHunger() <= 0;
    }

    /**
     * 経過時間に応じてPlayerの空腹度を減少させます。
     *
     * @param deltaSec
     *        前回の更新から今回の更新までに経過した秒数です。
     *
     * 空腹度の減少量は、
     *
     * HUNGER_DECAY_PER_SEC × deltaSec
     *
     * で求めます。
     *
     * このメソッドは1回のPlayer.tick(...)につき一度だけ呼びます。
     * 移動方向ごとに呼ぶと、横移動では2回、斜め移動では3回のように、
     * 同じ経過時間が重複して加算されてしまうためです。
     */
    public void tickHunger(double deltaSec) {
        if (deltaSec <= 0D) return;
        hunger = clamp(hunger - (HUNGER_DECAY_PER_SEC * deltaSec), MIN_HUNGER, MAX_HUNGER);
    }

    public int recoverHungerFromFruit(@Nullable FruitState fruit) {
        if (fruit == null) return 0;
        long weight = Math.max(0L, fruit.weight());
        int gainByWeight = (int) Math.max(8L, Math.min(45L, (weight + 9L) / 10L));
        int bonus = switch (fruit.maturity()) {
            case PERFECT -> 10;
            case RIPE -> 5;
            case UNRIPE, EMPTY -> 0;
        };
        return recoverHunger(gainByWeight + bonus);
    }

    public int recoverHunger(int amount) {
        int before = getHunger();
        hunger = clamp(hunger + Math.max(0, amount), MIN_HUNGER, MAX_HUNGER);
        return getHunger() - before;
    }

    public void draw(@NotNull Graphics2D g2, Component observer) {
        boolean movingHorizontally = moveLeft ^ moveRight;
        Image frame = pickFrame(movingHorizontally);
        if (frame != null) g2.drawImage(frame, (int) Math.round(x), (int) Math.round(y), lastDrawW, lastDrawH, observer);
        drawHeldItem(g2, observer, lastDrawW, lastDrawH);
    }

    public void synchronizeUpdateTime(long now) {
        lastUpdateAt = now;
    }

    private void updatePosition(double deltaSec, int minX, int maxX, int minY, int maxY, int drawW, int drawH) {
        double speed = isStarving() ? SPEED_PX_PER_SEC * STARVING_SPEED_MULTIPLIER : SPEED_PX_PER_SEC;

        double directionX = 0.0;
        double directionY = 0.0;

        if (moveLeft && !moveRight) {
            directionX = -1.0;
            facing = Direction.LEFT;
        } else if (moveRight && !moveLeft) {
            directionX = 1.0;
            facing = Direction.RIGHT;
        }

        if (moveUp && !moveDown) {
            directionY = -1.0;
            facing = Direction.UP;
        } else if (moveDown && !moveUp) {
            directionY = 1.0;
            facing = Direction.DOWN;
        }

        if (directionX != 0.0 && directionY != 0.0) {
            double diagonalScale = 1.0 / Math.sqrt(2.0);
            directionX *= diagonalScale;
            directionY *= diagonalScale;
        }

        double distance = speed * deltaSec;
        double nextX = x + directionX * distance;
        double nextY = y + directionY * distance;

        nextX = clamp(nextX, minX, maxX);
        nextY = clamp(nextY, minY, maxY);
        if (canMoveTo(nextX, y, drawW, drawH)) x = nextX;
        if (canMoveTo(x, nextY, drawW, drawH)) y = nextY;

    }

    private Image pickFrame(boolean movingHorizontally) {
        return switch (facing) {
            case LEFT -> movingHorizontally ? walkLeftFrames[frameIndex] : idleLeftFrame;
            case RIGHT -> movingHorizontally ? walkRightFrames[frameIndex] : idleRightFrame;
            case UP -> backFrame;
            case DOWN -> frontFrame;
        };
    }

    private static double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }

    /**
     * 指定された座標へPlayerを移動できるか判定します。
     *
     * @return
     *        どの通行不能領域とも重ならなければtrue、
     *        一つでも重なればfalseを返します。
     *
     * X軸とY軸を別々に判定することで、
     * 一方の軸だけ移動可能な場合は、その軸方向への移動を許可します。
     * これにより、障害物の縁に沿って動けるようになります。
     */
    private boolean canMoveTo(double testX, double testY, int drawW, int drawH) {
        if (blockedAreas.isEmpty()) {
            return true;
        }
        Rectangle me = new Rectangle((int) Math.round(testX), (int) Math.round(testY), drawW, drawH);
        for (Rectangle blocked : blockedAreas) {
            if (blocked != null && me.intersects(blocked)) {
                return false;
            }
        }
        return true;
    }

    private void drawHeldItem(@NotNull Graphics2D g2, Component observer, int drawW, int drawH) {
        if (heldFruit == null || heldFruit.icon() == null) {
            return;
        }
        if (facing != Direction.DOWN) {
            return;
        }

        int holdX = (int) Math.round(x + drawW * 0.22 + 2);
        int holdY = (int) Math.round(y + drawH * 0.80 + 10);
        int itemW = Math.max(16, drawW / 4);
        int itemH = Math.max(16, drawH / 4);
        g2.drawImage(heldFruit.icon(), holdX, holdY, itemW, itemH, observer);
    }

    /**
     * Playerの状態を1回分更新します。
     *<p>
     * このメソッドはBackground.tick()から、
     * Swing Timerが発火するたびに呼び出されます。
     *
     * @param width
     *        Playerが移動できる画面の横幅です。
     *
     * @param height
     *        Playerが移動できる画面の縦幅です。
     *
     * @param now
     *        今回の更新時点を表すミリ秒単位の時刻です。
     *        Background側で一度だけ取得した時刻を受け取ることで、
     *        同じtick内の処理が同じ時刻を基準にできます。
     */
    public void tick(int width, int height, long now) {
        /*
         * 画面サイズを基準に、Player画像の表示サイズを決定します。
         *
         * 計算結果は描画だけでなく、画面端の制限や木との衝突判定にも
         * 使用するため、draw()ではなく状態更新側で計算します。
         *
         * lastDrawWとlastDrawHへ保存することで、後で呼ばれるdraw()と
         * getBounds()が、今回のtickで決定した同じ大きさを使用できます。
         */
        int drawW = Math.max(40, (int) Math.round((width / 13.0) * PLAYER_SCALE));
        int drawH = Math.max(40, (int) Math.round((height / 8.0) * PLAYER_SCALE));

        this.lastDrawW = drawW;
        this.lastDrawH = drawH;

        /*
         * Player画像全体が画面内に収まるように、
         * 移動可能な最小座標と最大座標を計算します。
         *
         * 8ピクセル分の余白を残すため、
         * 左端と上端の最小値は8にしています。
         *
         * 右端と下端ではPlayer自身の表示サイズも差し引きます。
         */
        int minX = 8;
        int maxX = Math.max(minX, width - drawW - 8);
        int minY = 8;
        int maxY = Math.max(minY, height - drawH - 8);

        /*
         * xとyは初期値として-1を持っています。
         *
         * -1のままならPlayerがまだ一度も配置されていないと判断し、
         * 現在の画面サイズを基準に初期位置を決定します。
         *
         * 一度配置された後はxとyが0以上になるため、
         * 画面を再描画しても初期位置へ戻りません。
         */
        if (x < 0) x = width / 7.0;
        if (y < 0) y = Math.max(minY, height - drawH - 24.0);

        if (lastUpdateAt == 0L) lastUpdateAt = now;
        double deltaSec = (now - lastUpdateAt) / 1000.0;
        lastUpdateAt = now;

        /*
         * 空腹度は今回の経過時間に対して一度だけ更新します。
         *
         * 移動処理とは分離しているため、移動方向の数によって
         * 空腹度の減少が重複することはありません。
         */
        tickHunger(deltaSec);
        updatePosition(deltaSec, minX, maxX, minY, maxY, drawW, drawH);

        boolean movingHorizontally = moveLeft ^ moveRight;

        if (movingHorizontally) {
            if (lastFrameSwitchAt == 0L) lastFrameSwitchAt = now;

            if ((now - lastFrameSwitchAt) >= WALK_FRAME_INTERVAL_MS) {
                frameIndex = (frameIndex + 1) % walkRightFrames.length;
                lastFrameSwitchAt = now;
            }
        } else {
            frameIndex = 0;
            lastFrameSwitchAt = now;
        }
    }
}

