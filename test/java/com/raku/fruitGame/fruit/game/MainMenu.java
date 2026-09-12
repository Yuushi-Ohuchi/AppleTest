package com.raku.fruitGame.fruit.game;

import javax.swing.*;
import java.io.IOException;

/**
 * Swing版 FruitGame のメインメニュー。
 *
 * <p>機能:</p>
 * <ul>
 *   <li>Consoleモード起動ボタン</li>
 *   <li>画面遷移エフェクト確認ボタン</li>
 *   <li>終了ボタン</li>
 * </ul>
 */
public class MainMenu {
    public static void main(String[] args) {

        SwingUtilities.invokeLater(() -> {
            Frame frame;
            try {
                frame = new Frame();
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
            frame.showFrame();
        });
    }
}
