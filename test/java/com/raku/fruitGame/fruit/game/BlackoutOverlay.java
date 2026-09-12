package com.raku.fruitGame.fruit.game;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.awt.*;
import java.util.Objects;
import java.util.Random;

public class BlackoutOverlay {

    /**
     * 黒幕アニメーションが現在どの段階にあるかを表します。
     */
    private enum Phase {

        /**
         * まだ開始されていない状態です。
         */
        NOT_STARTED,

        /**
         * 黒幕が徐々に濃くなっている状態です。
         */
        FADING_IN,

        /**
         * 画面全体を黒くしたまま保持している状態です。
         * Backgroundは、このフェーズへ入った瞬間に背景を切り替えます。
         */
        HOLDING,

        /**
         * 黒幕が徐々に薄くなっている状態です。
         */
        FADING_OUT,

        /**
         * 黒幕アニメーションが終了した状態です。
         */
        FINISHED
    }

    /**
     * 黒幕アニメーションの現在の進行段階です。
     */
    private Phase phase = Phase.NOT_STARTED;

    /**
     * start()が呼ばれてから経過したミリ秒数です。
     * update(nowMillis)で更新され、paint()はこの値を読むだけです。
     */
    private long elapsedMillis;

    private static final int TILE_SIZE = 16;
    private final long durationMillis;
    private final long holdMillis;
    private long startedAt;

    private float[] @Nullable [] speedMap;

    private int cols = -1;
    private int rows = -1;

    private final Random random = new Random();
    private boolean holdPhaseEntered;

    public BlackoutOverlay(long durationMillis, long holdMillis) {
        this.durationMillis = Math.max(1L, durationMillis);
        this.holdMillis = Math.max(0L, holdMillis);
        this.startedAt = 0L;
        this.holdPhaseEntered = false;
    }

    public void start() {
        phase = Phase.FADING_IN;
        startedAt = System.currentTimeMillis();
        elapsedMillis = 0L;
        speedMap = null;
        cols = -1;
        rows = -1;
        holdPhaseEntered = false;
    }

    /**
     * 指定された時刻を基準に、黒幕アニメーションの状態を1回分更新します。
     *
     * このメソッドはBackground.tick()から約16ミリ秒ごとに呼ばれます。
     * 描画は行わず、開始時点からの経過時間、現在のフェーズ、
     * HOLDINGへ入った瞬間の通知を更新します。
     *
     * @param nowMillis
     *        今回のゲーム更新時点を表すミリ秒単位の時刻です。
     */
    public void update(long nowMillis) {
        /*
         * start()がまだ呼ばれていない場合、startedAtは0です。
         * アニメーションが開始されていないため、状態を更新しません。
         */
        if (startedAt == 0L) return;

        /*
         * nowMillisは現在時刻そのものです。
         *
         * フェーズの境界は「開始から何ミリ秒経過したか」を表すため、
         * 開始時刻startedAtとの差を求めます。
         */
        elapsedMillis = Math.max(0L, nowMillis - startedAt);

        /*
         * フェーズを更新する前の状態を保存します。
         *
         * 更新前と更新後を比較することで、
         * HOLDINGへ入った最初の1回だけを検出できます。
         */
        Phase previousPhase = phase;

        /*
         * 各フェーズが終了する経過時間を求めます。
         *
         * 例：
         * durationMillis = 600
         * holdMillis = 2000
         *
         * FADING_IN終了  = 600ms
         * HOLDING終了    = 2600ms
         * FADING_OUT終了 = 3200ms
         */
        long phase1End = durationMillis;
        long holdEnd = phase1End + holdMillis;
        long phase2End = holdEnd + durationMillis;

        /*
         * 開始からの経過時間に応じて、今回のフェーズを決定します。
         */
        if (elapsedMillis >= phase2End) phase = Phase.FINISHED;
        else if (elapsedMillis >= holdEnd) phase = Phase.FADING_OUT;
        else if (elapsedMillis >= phase1End) phase = Phase.HOLDING;
        else phase = Phase.FADING_IN;

        /*
         * 更新前がHOLDINGではなく、更新後がHOLDINGなら、
         * 今回のupdate()で初めてHOLDINGへ入ったことになります。
         *
         * HOLDING中の次回以降のupdate()では、
         * previousPhaseもphaseもHOLDINGになるため、
         * 通知は再び作られません。
         */
        if (previousPhase != Phase.HOLDING && phase == Phase.HOLDING)
            holdPhaseEntered = true;

    }

    /**
     * 黒保持フェーズに入った瞬間を 1 回だけ返します。
     */
    public boolean consumeEnteredHoldPhase() {
        if (holdPhaseEntered) {
            holdPhaseEntered = false;
            return true;
        }
        return false;
    }

    public void paint(@NotNull Graphics2D g2, int width, int height) {
        if (phase == Phase.NOT_STARTED || phase == Phase.FINISHED
                || width <= 0 || height <= 0) return;

        ensureSpeedMap(width, height);
        for (int ty = 0; ty < rows; ty++) {
            for (int tx = 0; tx < cols; tx++) {
                float speed = Objects.requireNonNull(speedMap[ty])[tx];
                float alpha01 = switch (phase) {
                    case NOT_STARTED -> 0.0F;
                    case FADING_IN -> clamp01((elapsedMillis / (float) durationMillis) * speed);
                    case HOLDING -> 1.0f;
                    case FADING_OUT -> {
                        long fadingOutElapsed = elapsedMillis - (durationMillis + holdMillis);
                        float p = clamp01((fadingOutElapsed / (float) durationMillis) * speed);
                        yield 1.0f - p;
                    }
                    case FINISHED -> 0.0f;
                };

                int alpha = (int) (alpha01 * 255.0f);

                int x = tx * TILE_SIZE;      // 左上 X 座標
                int y = ty * TILE_SIZE;      // 左上 Y 座標
                int w = Math.min(TILE_SIZE, width - x);
                int h = Math.min(TILE_SIZE, height - y);

                g2.setColor(new Color(0, 0, 0, alpha));
                g2.fillRect(x, y, w, h);
            }
        }
    }

    public boolean isFinished() {
        if (startedAt == 0L) return true;
        long total = durationMillis + holdMillis + durationMillis;
        return (System.currentTimeMillis() - startedAt) >= total;
    }

    private void ensureSpeedMap(int width, int height) {
        int newCols = (width + TILE_SIZE - 1) / TILE_SIZE;
        int newRows = (height + TILE_SIZE - 1) / TILE_SIZE;
        if (speedMap != null && newCols == cols && newRows == rows) {
            return;
        }
        cols = newCols;
        rows = newRows;
        speedMap = new float[rows][cols];

        for (int y = 0; y < rows; y++) {
            for (int x = 0; x < cols; x++) {
                Objects.requireNonNull(speedMap[y])[x] = 0.55f + random.nextFloat() * 1.20f;
            }
        }
    }

    private static float clamp01(float v) {
        return Math.max(0f, Math.min(1f, v));
    }
}
