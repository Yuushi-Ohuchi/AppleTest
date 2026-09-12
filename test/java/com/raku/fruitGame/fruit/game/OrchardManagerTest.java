package com.raku.fruitGame.fruit.game;

import com.raku.fruitGame.fruit.functionalClass.FruitRecord;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

public class OrchardManagerTest {
    @Test
    void harvestingPerfectFruitPreservesTasteAndMaturity() {
        OrchardManager orchardManager = new OrchardManager();
        OrchardManager.OrchardSlot slot = orchardManager.getSlot(0);
        assertNotNull(slot);

        slot.stage = FruitStage.PERFECT;
        slot.fruitCount = 1;
        FruitState harvested = orchardManager.tryHarvest(0);

        assertNotNull(harvested);
        assertEquals(FruitStage.PERFECT, harvested.maturity());
        assertEquals("最高においしい", harvested.taste());
    }

    @Test
    void restoreFromHistoryUsesRecordedMaturityDirectly() {
        OrchardManager orchardManager = new OrchardManager();
        FruitRecord record = new FruitRecord("名前に成熟度を含まない果物", "金色", 2L, "最高においしい", FruitStage.PERFECT, 120L, 0);
        Map<String, List<FruitRecord>> history = Map.of(record.fruitName(), List.of(record));
        orchardManager.restoreFromHistory(history);
        OrchardManager.OrchardSlot restoredSlot = orchardManager.getSlot(0);

        assertNotNull(restoredSlot);
        assertEquals(FruitStage.PERFECT, restoredSlot.stage);
        assertEquals(2, restoredSlot.fruitCount);
    }

    @Test
    void tryPlantSucceedsWithMatchingFruit() {
        OrchardManager orchardManager = new OrchardManager();
        FruitState banana = new FruitState("ripe_banana", "黄色", 100L, 1, "おいしい", FruitStage.RIPE, "おいしい / 熟した", null);

        OrchardManager.InteractionResult result = orchardManager.tryPlant(0, banana);
        assertEquals(OrchardManager.InteractionResult.PLANTED, result);

        OrchardManager.OrchardSlot slot = orchardManager.getSlot(0);
        assertNotNull(slot);
        assertEquals(FruitStage.UNRIPE, slot.stage);
        assertEquals(1, slot.fruitCount);
    }

    @Test
    void tryPlantRejectsUnknownItemOnAppleTree() {
        OrchardManager orchardManager = new OrchardManager();
        FruitState unknownItem = new FruitState("石", "灰色", 1L, 1, "", FruitStage.EMPTY, "果物ではないアイテム", null);

        OrchardManager.InteractionResult result = orchardManager.tryPlant(6, unknownItem);
        assertEquals(OrchardManager.InteractionResult.FAILED, result);

        OrchardManager.OrchardSlot slot = orchardManager.getSlot(6);
        assertNotNull(slot);
        assertEquals(FruitStage.EMPTY, slot.stage);
        assertEquals(0, slot.fruitCount);
    }

    @Test
    void tryPlantAcceptsAppleOnAppleTree() {
        OrchardManager orchardManager = new OrchardManager();
        FruitState apple = new FruitState("ripe_apple", "赤", 100L, 1, "おいしい", FruitStage.RIPE, "おいしい / 熟した", null);

        OrchardManager.InteractionResult result = orchardManager.tryPlant(6, apple);
        assertEquals(OrchardManager.InteractionResult.PLANTED, result);

        OrchardManager.OrchardSlot slot = orchardManager.getSlot(6);
        assertNotNull(slot);
        assertEquals(FruitStage.UNRIPE, slot.stage);
        assertEquals(1, slot.fruitCount);
    }
}