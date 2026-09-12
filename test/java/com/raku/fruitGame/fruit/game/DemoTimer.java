package com.raku.fruitGame.fruit.game;

import org.jetbrains.annotations.NotNull;

import javax.swing.*;

/**
 * ゲーム状態の定期的な更新と、画面の再描画要求を管理するクラスです。
 *<p>
 * 内部ではjavax.swing.Timerを使用し、約16ミリ秒ごとに、
 * 次の順序でBackgroundへ処理を依頼します。
 *<p>
 * 1. Background.tick()
 *    ゲーム状態を1回分更新します。
 *<p>
 * 2. Background.repaint()
 *    更新後の状態を画面へ反映するため、Swingへ再描画を要求します。
 *<p>
 * repaint()はpaint()をこの場で直接実行するメソッドではありません。
 * Swingへ再描画の必要性を通知し、実際の描画はSwingによって後から行われます。
 *<p>
 * 16ミリ秒は、およそ1秒間に62.5回の実行に相当します。
 * ただし、処理負荷などによって常に正確な16ミリ秒間隔になるとは限りません。
 *<p>
 * このクラスはTimerの開始と停止だけを管理し、
 * 実際のゲーム状態と描画内容はBackground側が担当します。
 */
public class DemoTimer {

    /**
     * 約16ミリ秒ごとに処理を発生させるSwing Timerです。
     *<p>
     * start()とstop()から同じTimerを操作する必要があるため、
     * コンストラクタ内のローカル変数ではなく、フィールドとして保持します。
     *<p>
     * finalは、コンストラクタで代入した後に、
     * 別のTimerへ参照を差し替えないことを表します。
     */
    private final @NotNull Timer timer;

    /**
     * Backgroundを更新対象および再描画対象として受け取り、
     * ゲーム用のTimerを一つ作成します。
     *<p>
     * @param background
     *        ゲーム状態の更新と画面描画を担当するBackground。
     *        Timerが動作するたびに、tick()とrepaint()を呼び出します。
     */
    public DemoTimer(@NotNull Background background) {
        /*
         * 第1引数の16は、処理を呼び出す間隔をミリ秒単位で指定しています。
         *
         * 第2引数は、Timerが発火したときに実行される処理です。
         * eventは今回使用していませんが、Timerの発火情報を受け取る仮引数です。
         */
        this.timer = new Timer(16, event -> {
            /*
             * 先にゲーム状態を更新します。
             *
             * 現段階では画面遷移のみですが、今後はPlayerの移動や
             * 果樹園の成長なども、このtick()から決められた順序で
             * 更新する予定です。
             */
            background.tick();

            /*
             * tick()で更新した後の状態を画面へ反映するため、
             * Swingへ再描画を要求します。
             *
             * repaint()は、この行で直ちにpaint()を直接呼ぶのではなく、
             * Swingへ再描画の必要性を通知します。
             */
            background.repaint();
        });

        /*
         * trueを指定すると、Timerは一度だけで終了せず、
         * stop()されるまで約16ミリ秒ごとに処理を繰り返します。
         */
        this.timer.setRepeats(true);
    }

    /**
     * Timerが停止中の場合にだけ、定期更新を開始します。
     *<p>
     * 既に実行中であれば何もしません。
     */
    public void start() {
        if (!timer.isRunning()) {
            /*
             * コンストラクタで一度だけ作成したSwing Timerを開始します。
             *
             * 新しいTimerをここで作るのではなく、フィールドtimerに
             * 保存されている同一のTimerを再利用します。
             */
            timer.start();
        }
    }

    /**
     * Timerが実行中の場合にだけ、定期更新を停止します。
     *<p>
     * Timerオブジェクト自体を削除する処理ではありません。
     * 停止後もstart()を呼べば、同じTimerを再開できます。
     */
    public void stop() {
        if (timer.isRunning()) {
            timer.stop();
        }
    }
}