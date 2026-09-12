package com.raku.fruitGame.fruit.game;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class PlayerTest {
    @Test
    void perfectFruitRestoresMoreHungerThanRipeFruit() {
        Player ripePlayer = new Player();
        ripePlayer.tickHunger(1000.0);
        FruitState ripeFruit = new FruitState("試験用果物", "赤", 100L, 1, "おいしい", FruitStage.RIPE, "試験用", null);

        int ripeRecovered = ripePlayer.recoverHungerFromFruit(ripeFruit);

        Player perfectPlayer = new Player();
        perfectPlayer.tickHunger(1000.0);
        FruitState perfectFruit = new FruitState("試験用果物", "赤", 100L, 1, "最高においしい", FruitStage.PERFECT, "試験用", null);

        int perfectRecovered = perfectPlayer.recoverHungerFromFruit(perfectFruit);
        assertTrue(perfectRecovered > ripeRecovered);
    }

    @Test
    void hungerDoesNotExceedMaximum() {
        Player player = new Player();
        int recovered = player.recoverHunger(1000);

        assertEquals(0, recovered);
        assertEquals(100, player.getHunger());
    }

    @Test
    void hungerRecoveryIsLimitedToMaximum() {
        Player player = new Player();
        player.tickHunger(250.0);
        assertEquals(50, player.getHunger());

        int recovered = player.recoverHunger(1000);
        assertEquals(50, recovered);
        assertEquals(100, player.getHunger());
    }

    @Test
    void synchronizeUpdateTimePreventsLargeHungerJump() {
        Player player = new Player();

        player.tick(800, 600, 1000L);
        player.synchronizeUpdateTime(301000L);
        player.tick(800, 600, 302000L);

        assertEquals(100, player.getHunger());
    }
}
