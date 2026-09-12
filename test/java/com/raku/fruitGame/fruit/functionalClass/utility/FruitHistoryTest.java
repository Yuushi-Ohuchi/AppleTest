package com.raku.fruitGame.fruit.functionalClass.utility;

import com.raku.fruitGame.fruit.functionalClass.FruitRecord;
import com.raku.fruitGame.fruit.game.FruitStage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * FruitHistory の保存・復元整合性を確認するテスト。
 */
class FruitHistoryTest {
    @TempDir
    Path temporaryDirectory;

    @Test
    void saveAndLoadKeepsData() throws IOException {
        Path testPath = temporaryDirectory.resolve("fruit_history.csv");
        // 1) 保存元履歴を作る
        FruitHistory fruitHistory = new FruitHistory();
        fruitHistory.recordCreation("りんご", "RED", 150L);
        fruitHistory.recordCreation("ばなな", "YELLOW", 120L);
        fruitHistory.recordCreation("りんご", "RED", 150L); // 同一内容でも、バッグ内では別々の2個として保存される

        assertEquals(3, fruitHistory.size());

        // 2) CSV 保存できることを確認
        fruitHistory.saveCsv(testPath);
        assertTrue(Files.exists(testPath));

        // 3) 保存したCSVを読み込み直し、内容一致を検証
        fruitHistory.loadCsv(testPath);

        assertEquals(3, fruitHistory.size());
        assertEquals(2, fruitHistory.getHistoryView("りんご").size());
        assertEquals(150L, fruitHistory.getHistoryView("りんご").get(0).weight());

        // 4) 後始末
        Files.deleteIfExists(testPath);
    }

    @Test
    void testPerfectFruitIsRestoredCompletely() throws IOException {
        Path testPath = temporaryDirectory.resolve("fruit_history.csv");

        FruitHistory firstHistory = new FruitHistory();
        FruitHistory secondHistory = new FruitHistory();

        firstHistory.recordCreation("りんご", "あかちゃいろ", 1000000000L, "おいしい", FruitStage.PERFECT, 100, 1);
        List<FruitRecord> apple = firstHistory.getHistoryView("りんご");
        assertEquals("あかちゃいろ", apple.get(0).color());
        assertEquals(1000000000L, apple.get(0).weight());
        assertEquals("おいしい", apple.get(0).taste());
        assertEquals(FruitStage.PERFECT, apple.get(0).maturity());
        assertEquals(100, apple.get(0).elapsedSeconds());
        assertEquals(1, apple.get(0).treeId());


        firstHistory.recordCreation("ばなな", "きいろ", 200L, "おいしい", FruitStage.PERFECT, 120, 2);
        firstHistory.recordCreation("ばなな", "くろいろ", 150L, "まずい", FruitStage.PERFECT, 300, 3);

        firstHistory.saveCsv(testPath);
        firstHistory.clearAll();
        secondHistory.loadCsv(testPath);
        List<FruitRecord> banana = secondHistory.getHistoryView("ばなな");

        assertEquals("きいろ", banana.get(0).color());
        assertEquals(200L, banana.get(0).weight());
        assertEquals("おいしい", banana.get(0).taste());
        assertEquals(FruitStage.PERFECT, banana.get(0).maturity());
        assertEquals(120, banana.get(0).elapsedSeconds());
        assertEquals(2, banana.get(0).treeId());

        assertEquals("くろいろ", banana.get(1).color());
        assertEquals(150L, banana.get(1).weight());
        assertEquals("まずい", banana.get(1).taste());
        assertEquals(FruitStage.PERFECT, banana.get(1).maturity());
        assertEquals(300, banana.get(1).elapsedSeconds());
        assertEquals(3, banana.get(1).treeId());

        List<FruitRecord> restoredApples = secondHistory.getHistoryView("りんご");
        assertEquals(1, restoredApples.size());
    }

    @Test
    void identicalBagRecordsCanBeStoredSeparately() {
        FruitHistory fruitHistory = new FruitHistory();
        fruitHistory.recordCreation("りんご", "RED", 150L, "おいしい", FruitStage.RIPE, 0, -1);
        fruitHistory.recordCreation("りんご", "RED", 150L, "おいしい", FruitStage.RIPE, 0, -1);

        assertEquals(2, fruitHistory.getHistoryView("りんご").size());
    }

    @Test
    void failedCsvLoadDoesNotDestroyExistingHistory() throws IOException {
        Path testPath = temporaryDirectory.resolve("fruit_history.csv");
        FruitHistory fruitHistory = new FruitHistory();

        fruitHistory.recordCreation(
                "りんご",
                "RED",
                150L,
                "おいしい",
                FruitStage.RIPE,
                0L,
                -1
        );
        fruitHistory.saveCsv(testPath);

        assertEquals(1, fruitHistory.size());
        assertThrows(IOException.class, () -> fruitHistory.loadCsv(temporaryDirectory));
        assertEquals(1, fruitHistory.size());
    }

    @Test
    void resetCsvClearsHistoryAndDeletesFileImmediately() throws IOException {
        Path testPath = temporaryDirectory.resolve("fruit_history.csv");
        FruitHistory fruitHistory = new FruitHistory();
        fruitHistory.recordCreation("りんご", "RED", 150L);
        fruitHistory.saveCsv(testPath);

        assertTrue(Files.exists(testPath));
        assertEquals(1, fruitHistory.size());

        fruitHistory.resetCsv(testPath);

        assertFalse(Files.exists(testPath));
        assertEquals(0, fruitHistory.size());
    }

    @Test
    void invalidWeightDoesNotReplaceExistingHistory() throws IOException {
        FruitHistory fruitHistory = new FruitHistory();
        fruitHistory.recordCreation("りんご", "RED", 150L);

        assertEquals(1, fruitHistory.size());
        String invalidCsv =
                """
                        timestamp,fruitName,color,weight,taste,maturity,elapsedSeconds,treeId
                        2026-09-11T00:00:00,"ばなな","黄色",数値ではない,\
                        "おいしい",RIPE,0,-1
                        """;

        Path csvPath = temporaryDirectory.resolve("invalid_weight.csv");
        Files.writeString(csvPath, invalidCsv, StandardCharsets.UTF_8);

        IOException exception = assertThrows(IOException.class, () -> fruitHistory.loadCsv(csvPath));

        assertTrue(exception.getMessage().contains("重量"));
        assertEquals(1, fruitHistory.size());
        assertEquals(1, fruitHistory.getHistoryView("りんご").size());
        assertTrue(fruitHistory.getHistoryView("ばなな").isEmpty());
    }

    @Test
    void invalidMaturityDoesNotReplaceExistingHistory() throws IOException {
        FruitHistory fruitHistory = new FruitHistory();
        fruitHistory.recordCreation("りんご", "RED", 150L);
        assertEquals(1, fruitHistory.size());

        String invalidCsv =
                """
                        timestamp,fruitName,color,weight,taste,maturity,elapsedSeconds,treeId
                        2026-09-11T00:00:00,"ばなな","黄色",100,\
                        "おいしい",RIPEE,0,-1
                        """;

        Path csvPath = temporaryDirectory.resolve("invalid_maturityText.csv");
        Files.writeString(csvPath, invalidCsv, StandardCharsets.UTF_8);

        IOException exception = assertThrows(IOException.class, () -> fruitHistory.loadCsv(csvPath));

        assertTrue(exception.getMessage().contains("成熟度"));
        assertEquals(1, fruitHistory.size());
        assertEquals(1, fruitHistory.getHistoryView("りんご").size());
        assertTrue(fruitHistory.getHistoryView("ばなな").isEmpty());
    }

    @Test
    void invalidElapsedTimeDoesNotReplaceExistingHistory() throws IOException {
        FruitHistory fruitHistory = new FruitHistory();
        fruitHistory.recordCreation("りんご", "RED", 150L);
        assertEquals(1, fruitHistory.size());

        String invalidCsv =
                """
                        timestamp,fruitName,color,weight,taste,maturity,elapsedSeconds,treeId
                        2026-09-11T00:00:00,"ばなな","黄色",100,\
                        "おいしい",RIPE,数値ではない,-1
                        """;

        Path csvPath = temporaryDirectory.resolve("invalid_elapsedTime.csv");
        Files.writeString(csvPath, invalidCsv, StandardCharsets.UTF_8);

        IOException exception = assertThrows(IOException.class, () -> fruitHistory.loadCsv(csvPath));

        assertTrue(exception.getMessage().contains("経過秒数"));
        assertEquals(1, fruitHistory.size());
        assertEquals(1, fruitHistory.getHistoryView("りんご").size());
        assertTrue(fruitHistory.getHistoryView("ばなな").isEmpty());
    }

    @Test
    void invalidTreeIdDoesNotReplaceExistingHistory() throws IOException {
        FruitHistory fruitHistory = new FruitHistory();
        fruitHistory.recordCreation("りんご", "RED", 150L);
        assertEquals(1, fruitHistory.size());

        String invalidCsv =
                """
                        timestamp,fruitName,color,weight,taste,maturity,elapsedSeconds,treeId
                        2026-09-11T00:00:00,"ばなな","黄色",100,\
                        "おいしい",RIPE,0,数値ではない
                        """;

        Path csvPath = temporaryDirectory.resolve("invalid_treeId.csv");
        Files.writeString(csvPath, invalidCsv, StandardCharsets.UTF_8);

        IOException exception = assertThrows(IOException.class, () -> fruitHistory.loadCsv(csvPath));

        assertEquals(1, fruitHistory.size());
        assertEquals(1, fruitHistory.getHistoryView("りんご").size());
        assertTrue(fruitHistory.getHistoryView("ばなな").isEmpty());
        assertTrue(exception.getMessage().contains("木ID"));
    }

    @Test
    void insufficientColumnsDoNotReplaceExistingHistory() throws IOException {
        FruitHistory fruitHistory = new FruitHistory();
        fruitHistory.recordCreation("りんご", "RED", 150L);

        String invalidCsv =
                """
                        timestamp,fruitName,color,weight,taste,maturity,elapsedSeconds,treeId
                        2026-09-11T00:00:00,"ばなな","黄色"
                        """;

        Path csvPath = temporaryDirectory.resolve("insufficient_columns.csv");
        Files.writeString(csvPath, invalidCsv, StandardCharsets.UTF_8);
        IOException exception = assertThrows(IOException.class, () -> fruitHistory.loadCsv(csvPath));
        assertTrue(exception.getMessage().contains("列数"));
        assertEquals(1, fruitHistory.size());
        assertEquals(1, fruitHistory.getHistoryView("りんご").size());
        assertTrue(fruitHistory.getHistoryView("ばなな").isEmpty());
    }

    @Test
    void missingHeaderDoesNotReplaceExistingHistory() throws IOException {
        FruitHistory fruitHistory = new FruitHistory();
        fruitHistory.recordCreation("りんご", "RED", 150L);

        String invalidCsv =
                """
                        2026-09-11T00:00:00,"ばなな","黄色",100,\
                        "おいしい",RIPE,0,-1
                        """;

        Path csvPath = temporaryDirectory.resolve("missing_header.csv");
        Files.writeString(csvPath, invalidCsv, StandardCharsets.UTF_8);
        IOException exception = assertThrows(IOException.class, () -> fruitHistory.loadCsv(csvPath));
        assertTrue(exception.getMessage().contains("ヘッダー"));

        assertEquals(1, fruitHistory.size());
        assertEquals(1, fruitHistory.getHistoryView("りんご").size());
        assertTrue(fruitHistory.getHistoryView("ばなな").isEmpty());
    }

    @Test
    void emptyCsvDoesNotReplaceExistingHistory() throws IOException {
        FruitHistory fruitHistory = new FruitHistory();
        fruitHistory.recordCreation("りんご", "RED", 150L);
        Path csvPath = temporaryDirectory.resolve("empty.csv");
        Files.writeString(csvPath, "", StandardCharsets.UTF_8);
        IOException exception = assertThrows(IOException.class, () -> fruitHistory.loadCsv(csvPath));

        assertTrue(exception.getMessage().contains("空"));
        assertEquals(1, fruitHistory.size());
        assertEquals(1, fruitHistory.getHistoryView("りんご").size());
    }

    @Test
    void headerOnlyCsvLoadsAsEmptyHistory() throws IOException {
        FruitHistory fruitHistory = new FruitHistory();
        fruitHistory.recordCreation("りんご", "RED", 150L);

        String header = "timestamp,fruitName,color,weight,taste,maturity,elapsedSeconds,treeId\n";
        Path csvPath = temporaryDirectory.resolve("headerOnly.csv");
        Files.writeString(csvPath, header, StandardCharsets.UTF_8);
        fruitHistory.loadCsv(csvPath);

        assertEquals(0, fruitHistory.size());
        assertTrue(fruitHistory.viewAll().isEmpty());
        assertTrue(fruitHistory.getHistoryView("りんご").isEmpty());
    }

    @Test
    void invalidTimestampDoesNotReplaceExistingHistory() throws IOException {
        FruitHistory fruitHistory = new FruitHistory();

        fruitHistory.recordCreation("りんご", "RED", 150L);
        String invalidCsv =
                """
                        timestamp,fruitName,color,weight,taste,maturity,elapsedSeconds,treeId
                        日時ではない,"ばなな","黄色",100,"おいしい",RIPE,0,-1
                        """;

        Path csvPath = temporaryDirectory.resolve("invalid_timestamp.csv");
        Files.writeString(csvPath, invalidCsv, StandardCharsets.UTF_8);
        IOException exception = assertThrows(IOException.class, () -> fruitHistory.loadCsv(csvPath));

        assertTrue(exception.getMessage().contains("日時"));
        assertEquals(1, fruitHistory.size());
        assertEquals(1, fruitHistory.getHistoryView("りんご").size());
        assertTrue(fruitHistory.getHistoryView("ばなな").isEmpty());
    }

    @Test
    void nonPositiveWeightDoesNotReplaceExistingHistory() throws IOException {
        FruitHistory fruitHistory = new FruitHistory();
        fruitHistory.recordCreation("りんご", "RED", 150L);

        String invalidCsv =
                """
                        timestamp,fruitName,color,weight,taste,maturity,elapsedSeconds,treeId
                        2026-09-11T00:00:00,"ばなな","黄色",-100,"おいしい",RIPE,0,-1
                        """;

        Path csvPath = temporaryDirectory.resolve("non_positive_weight.csv");
        Files.writeString(csvPath, invalidCsv, StandardCharsets.UTF_8);
        IOException exception = assertThrows(IOException.class, () -> fruitHistory.loadCsv(csvPath));

        assertTrue(exception.getMessage().contains("重量は1以上"));
        assertEquals(1, fruitHistory.size());
        assertEquals(1, fruitHistory.getHistoryView("りんご").size());
        assertTrue(fruitHistory.getHistoryView("ばなな").isEmpty());
    }

    @Test
    void negativeElapsedSecondsDoesNotReplaceExistingHistory() throws IOException {
        FruitHistory fruitHistory = new FruitHistory();
        fruitHistory.recordCreation("りんご", "RED", 150L);

        String invalidCsv =
                """
                        timestamp,fruitName,color,weight,taste,maturity,elapsedSeconds,treeId
                        2026-09-11T00:00:00,"ばなな","黄色",100,"おいしい",RIPE,-10,-1
                        """;

        Path csvPath = temporaryDirectory.resolve("negative_elapesd_seconds.csv");
        Files.writeString(csvPath, invalidCsv, StandardCharsets.UTF_8);
        IOException exception = assertThrows(IOException.class, () -> fruitHistory.loadCsv(csvPath));

        assertTrue(exception.getMessage().contains("経過秒数は0以上"));
        assertEquals(1, fruitHistory.size());
        assertEquals(1, fruitHistory.getHistoryView("りんご").size());
        assertTrue(fruitHistory.getHistoryView("ばなな").isEmpty());
    }

    @Test
    void treeIdLessThanMinusOneDoesNotReplaceExistingHistory() throws IOException {
        FruitHistory fruitHistory = new FruitHistory();
        fruitHistory.recordCreation("りんご", "RED", 150L);
        String invalidCsv = """
                timestamp,fruitName,color,weight,taste,maturity,elapsedSeconds,treeId
                2026-09-11T00:00:00,"ばなな","黄色",100,"おいしい",RIPE,0,-2
                """;

        Path csvPath = temporaryDirectory.resolve("less_than_minus_one.csv");
        Files.writeString(csvPath, invalidCsv, StandardCharsets.UTF_8);
        IOException exception = assertThrows(IOException.class, () -> fruitHistory.loadCsv(csvPath));

        assertTrue(exception.getMessage().contains("木IDは-1以上"));
        assertEquals(1, fruitHistory.size());
        assertEquals(1, fruitHistory.getHistoryView("りんご").size());
        assertTrue(fruitHistory.getHistoryView("ばなな").isEmpty());
    }

    @Test
    void recordCreationRejectsTreeIdLessThanMinusOne() {
        FruitHistory fruitHistory = new FruitHistory();

        assertThrows(IllegalArgumentException.class, () -> fruitHistory.recordCreation("りんご", "RED", 150L, "おいしい", FruitStage.RIPE, 0L, -2));
        assertEquals(0, fruitHistory.size());
    }

    @Test
    void recordCreationRejectsZeroWeight() {
        FruitHistory fruitHistory = new FruitHistory();

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> fruitHistory.recordCreation("りんご", "RED", 0L, "おいしい", FruitStage.RIPE, 0L, -1));
        assertTrue(exception.getMessage().contains("weight"));
        assertEquals(0, fruitHistory.size());
    }

    @Test
    void recordCreationRejectsNegativeWeight() {
        FruitHistory fruitHistory = new FruitHistory();

        assertThrows(IllegalArgumentException.class, () -> fruitHistory.recordCreation("りんご", "RED", -100L, "おいしい", FruitStage.RIPE, 0L, -1));
        assertEquals(0, fruitHistory.size());
    }

    @Test
    void recordCreationRejectsNegativeElapsedSeconds() {
        FruitHistory fruitHistory = new FruitHistory();

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> fruitHistory.recordCreation("りんご", "RED", 150L, "おいしい", FruitStage.RIPE, -1L, -1));
        assertTrue(exception.getMessage().contains("elapsedSeconds"));
        assertEquals(0, fruitHistory.size());
    }

    @Test
    void recordCreationRejectsNullFruitName() {
        FruitHistory fruitHistory = new FruitHistory();

        assertThrows(IllegalArgumentException.class, () -> fruitHistory.recordCreation(null, "RED", 150L, "おいしい", FruitStage.RIPE, 0L, -1));
        assertEquals(0, fruitHistory.size());
    }

    @Test
    void recordCreationRejectsEmptyFruitName() {
        FruitHistory fruitHistory = new FruitHistory();

        assertThrows(IllegalArgumentException.class, () -> fruitHistory.recordCreation("", "RED", 150L, "おいしい", FruitStage.RIPE, 0L, -1));
        assertEquals(0, fruitHistory.size());
    }

    @Test
    void recordCreationRejectsBlankFruitName() {
        FruitHistory fruitHistory = new FruitHistory();

        assertThrows(IllegalArgumentException.class, () -> fruitHistory.recordCreation("   ", "RED", 150L, "おいしい", FruitStage.RIPE, 0L, -1));
        assertEquals(0, fruitHistory.size());
    }

    @Test
    void recordCreationRejectsNullColor() {
        FruitHistory fruitHistory = new FruitHistory();

        assertThrows(IllegalArgumentException.class, () -> fruitHistory.recordCreation("りんご", null, 150L, "おいしい", FruitStage.RIPE, 0L, -1));
        assertEquals(0, fruitHistory.size());
    }

    @Test
    void recordCreationRejectsNullTaste() {
        FruitHistory fruitHistory = new FruitHistory();

        assertThrows(IllegalArgumentException.class, () -> fruitHistory.recordCreation("りんご", "RED", 150L, null, FruitStage.RIPE, 0L, -1));
        assertEquals(0, fruitHistory.size());
    }

    @Test
    void recordCreationRejectsNullMaturity() {
        FruitHistory fruitHistory = new FruitHistory();

        assertThrows(IllegalArgumentException.class, () -> fruitHistory.recordCreation("りんご", "RED", 150L, "おいしい", null, 0L, -1));
        assertEquals(0, fruitHistory.size());
    }

    @Test
    void recordCreationAcceptsMinimumValidValues() {
        FruitHistory fruitHistory = new FruitHistory();

        fruitHistory.recordCreation("りんご", "", 1L, "", FruitStage.RIPE, 0L, -1);
        assertEquals(1, fruitHistory.size());
        assertEquals(1, fruitHistory.getHistoryView("りんご").size());
    }

    @Test
    void recordCreationFromTextAcceptsValidValues() {
        FruitHistory fruitHistory = new FruitHistory();

        fruitHistory.recordCreationFromText("りんご", "RED", "150", "おいしい", "RIPE", "0", "-1");
        assertEquals(1, fruitHistory.size());
        FruitRecord record = fruitHistory.getHistoryView("りんご").get(0);

        assertEquals(150L, record.weight());
        assertEquals(FruitStage.RIPE, record.maturity());
        assertEquals(0L, record.elapsedSeconds());
        assertEquals(-1, record.treeId());
    }

    @Test
    void recordCreationFromTextRejectsInvalidWeight() {
        FruitHistory fruitHistory = new FruitHistory();

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> fruitHistory.recordCreationFromText("りんご", "RED", "重い", "おいしい", "RIPE", "0", "-1"));
        assertTrue(exception.getMessage().contains("重量"));
        assertEquals(0, fruitHistory.size());
    }

    @Test
    void replaceLatestBagRecordReplacesLatestRecord() {
        FruitHistory fruitHistory = new FruitHistory();
        fruitHistory.recordCreation("りんご", "RED", 150L, "おいしい", FruitStage.RIPE, 0L, -1);
        FruitRecord replacement = new FruitRecord("りんご", "RED", 100L, "おいしい", FruitStage.RIPE, 0L, -1);
        fruitHistory.replaceLatestBagRecord("りんご", replacement);

        List<FruitRecord> records = fruitHistory.getHistoryView("りんご");
        assertEquals(1, records.size());
        assertEquals(100L, records.get(0).weight());
    }

    @Test
    void replaceLatestBagRecordRejectsZeroWeight() {
        FruitHistory fruitHistory = new FruitHistory();
        fruitHistory.recordCreation("りんご", "RED", 150L, "おいしい", FruitStage.RIPE, 0L, -1);
        FruitRecord replacement = new FruitRecord("りんご", "RED", 0L, "おいしい", FruitStage.RIPE, 0L, -1);
        assertThrows(IllegalArgumentException.class, () -> fruitHistory.replaceLatestBagRecord("りんご", replacement));

        List<FruitRecord> records = fruitHistory.getHistoryView("りんご");
        assertEquals(1, records.size());
        assertEquals(150L, records.get(0).weight());
    }

    @Test
    void removeTreeRecordRemovesMatchingTreeOnly() {
        FruitHistory fruitHistory = new FruitHistory();
        fruitHistory.recordCreation("りんご", "RED", 150L, "おいしい", FruitStage.RIPE, 0L, -1);
        fruitHistory.recordCreation("ばなな", "YELLOW", 1L, "なし", FruitStage.UNRIPE, 30L, 0);
        fruitHistory.removeTreeRecord(0);

        assertEquals(1, fruitHistory.size());
        assertEquals(1, fruitHistory.getHistoryView("りんご").size());
    }

    @Test
    void removeTreeRecordRejectsNegativeTreeId() {
        FruitHistory fruitHistory = new FruitHistory();
        fruitHistory.recordCreation("りんご", "RED", 150L);
        fruitHistory.recordCreation("ばなな", "YELLOW", 120L);

        assertThrows(IllegalArgumentException.class, () -> fruitHistory.removeTreeRecord(-1));
        assertEquals(2, fruitHistory.size());
        assertEquals(1, fruitHistory.getHistoryView("りんご").size());
        assertEquals(1, fruitHistory.getHistoryView("ばなな").size());
    }

    @Test
    void upsertTreeStateReplacesExistingTreeState() {
        FruitHistory fruitHistory = new FruitHistory();
        fruitHistory.upsertTreeState(0, "未熟なりんご", "緑", 1L, "なし", FruitStage.UNRIPE, 30L);
        fruitHistory.upsertTreeState(0, "りんご", "赤", 2L, "おいしい", FruitStage.RIPE, 120L);

        assertEquals(1, fruitHistory.size());
        assertTrue(fruitHistory.getHistoryView("未熟なりんご").isEmpty());
        List<FruitRecord> apples = fruitHistory.getHistoryView("りんご");

        assertEquals(1, apples.size());
        assertEquals(0, apples.get(0).treeId());
        assertEquals(FruitStage.RIPE, apples.get(0).maturity());
        assertEquals(120L, apples.get(0).elapsedSeconds());
    }

    @Test
    void upsertTreeStateRejectsNegativeTreeId() {
        FruitHistory fruitHistory = new FruitHistory();

        assertThrows(IllegalArgumentException.class, () -> fruitHistory.upsertTreeState(-1, "りんご", "RED", 1L, "なし", FruitStage.UNRIPE, 0L));
        assertEquals(0, fruitHistory.size());
    }

    @Test
    void excessColumnsDoNotReplaceExistingHistory() throws IOException {
        FruitHistory fruitHistory = new FruitHistory();
        fruitHistory.recordCreation("りんご", "RED", 150L);

        String invalidCsv =
                """
                        timestamp,fruitName,color,weight,taste,maturity,elapsedSeconds,treeId
                        2026-09-11T00:00:00,"ばなな","黄色",100,"おいしい",RIPE,0,-1,"余分な列"
                        """;

        Path csvPath = temporaryDirectory.resolve("excess_columns.csv");
        Files.writeString(csvPath, invalidCsv, StandardCharsets.UTF_8);
        IOException exception = assertThrows(IOException.class, () -> fruitHistory.loadCsv(csvPath));

        assertTrue(exception.getMessage().contains("列数"));
        assertEquals(1, fruitHistory.size());
        assertEquals(1, fruitHistory.getHistoryView("りんご").size());
        assertTrue(fruitHistory.getHistoryView("ばなな").isEmpty());
    }

    @Test
    void legacyFourColumnCsvDoesNotReplaceExistingHistory()
            throws IOException {
        FruitHistory fruitHistory = new FruitHistory();
        fruitHistory.recordCreation("りんご", "RED", 150L);

        String invalidCsv =
                """
                        timestamp,fruitName,color,weight,taste,maturity,elapsedSeconds,treeId
                        2026-09-11T00:00:00,"ばなな","黄色",100
                        """;

        Path csvPath = temporaryDirectory.resolve("legacy_four_columns.csv");
        Files.writeString(csvPath, invalidCsv, StandardCharsets.UTF_8);
        IOException exception = assertThrows(IOException.class, () -> fruitHistory.loadCsv(csvPath));

        assertTrue(exception.getMessage().contains("期待列数: 8"));
        assertEquals(1, fruitHistory.size());
        assertTrue(fruitHistory.getHistoryView("ばなな").isEmpty());
    }

    @Test
    void completedEightColumnCsvLoadsSuccessfully() throws IOException {
        FruitHistory fruitHistory = new FruitHistory();

        String csv =
                """
                        timestamp,fruitName,color,weight,taste,maturity,elapsedSeconds,treeId
                        2026-09-11T00:00:00,"りんご","RED",150,"",RIPE,0,-1
                        """;

        Path csvPath = temporaryDirectory.resolve("completed_eight_columns.csv");
        Files.writeString(csvPath, csv, StandardCharsets.UTF_8);
        fruitHistory.loadCsv(csvPath);
        List<FruitRecord> records = fruitHistory.getHistoryView("りんご");

        assertEquals(1, records.size());
        assertEquals("", records.get(0).taste());
        assertEquals(FruitStage.RIPE, records.get(0).maturity());
        assertEquals(0L, records.get(0).elapsedSeconds());
        assertEquals(-1, records.get(0).treeId());
    }

    @Test
    void unclosedQuoteDoesNotReplaceExistingHistory() throws IOException {
        FruitHistory fruitHistory = new FruitHistory();
        fruitHistory.recordCreation("りんご", "RED", 150L);

        String invalidCsv =
                """
                timestamp,fruitName,color,weight,taste,maturity,elapsedSeconds,treeId
                2026-09-11T00:00:00,"ばなな","黄色",100,"おいしい",RIPE,0,"-1
                """;

        Path csvPath = temporaryDirectory.resolve("unclosed_quote.csv");
        Files.writeString(csvPath, invalidCsv, StandardCharsets.UTF_8);
        IOException exception = assertThrows(IOException.class, () -> fruitHistory.loadCsv(csvPath));
        assertTrue(exception.getMessage().contains("引用符"));

        assertEquals(1, fruitHistory.size());
        assertEquals(1, fruitHistory.getHistoryView("りんご").size());
        assertTrue(fruitHistory.getHistoryView("ばなな").isEmpty());
    }

    @Test
    void escapedQuoteIsRestoredCorrectly() throws IOException {
        FruitHistory fruitHistory = new FruitHistory();

        String csv =
                """
                timestamp,fruitName,color,weight,taste,maturity,elapsedSeconds,treeId
                2026-09-11T00:00:00,"甘い""りんご","赤",150,"おいしい",RIPE,0,-1
                """;

        Path csvPath = temporaryDirectory.resolve("escaped_quote.csv");
        Files.writeString(csvPath, csv, StandardCharsets.UTF_8);
        fruitHistory.loadCsv(csvPath);

        assertEquals(1, fruitHistory.getHistoryView("甘い\"りんご").size());
    }

    @Test
    void characterAfterClosingQuoteDoesNotReplaceExistingHistory() throws IOException {
        FruitHistory fruitHistory = new FruitHistory();
        fruitHistory.recordCreation("りんご", "RED", 150L);

        String invalidCsv =
                """
                timestamp,fruitName,color,weight,taste,maturity,elapsedSeconds,treeId
                2026-09-11T00:00:00,"ばなな"x,"黄色",100,"おいしい",RIPE,0,-1
                """;

        Path csvPath = temporaryDirectory.resolve("character_after_closing_quote.csv");
        Files.writeString(csvPath, invalidCsv, StandardCharsets.UTF_8);
        IOException exception = assertThrows(IOException.class, () -> fruitHistory.loadCsv(csvPath));

        assertTrue(exception.getMessage().contains("引用符"));
        assertEquals(1, fruitHistory.size());
        assertEquals(1, fruitHistory.getHistoryView("りんご").size());
        assertTrue(fruitHistory.getHistoryView("ばななx").isEmpty());
    }

    @Test
    void saveCsvReplacesExistingFileCompletely() throws IOException {
        Path csvPath = temporaryDirectory.resolve("history.csv");

        Files.writeString(csvPath, "古い壊れた内容", StandardCharsets.UTF_8);
        FruitHistory firstHistory = new FruitHistory();
        firstHistory.recordCreation("りんご", "RED", 150L);
        firstHistory.saveCsv(csvPath);

        List<String> lines = Files.readAllLines(csvPath, StandardCharsets.UTF_8);

        assertEquals("timestamp,fruitName,color,weight,taste,maturity,elapsedSeconds,treeId", lines.get(0));
        assertEquals(2, lines.size());
        assertTrue(lines.get(1).contains("りんご"));
        assertFalse(lines.get(1).contains("古い壊れた内容"));

        try (var paths = Files.list(temporaryDirectory)) {
            List<Path> temporaryFiles = paths.filter(path -> path.getFileName().toString().endsWith(".tmp")).toList();

            assertTrue(temporaryFiles.isEmpty());
        }
    }

    @Test
    void failedCsvSaveDoesNotChangeHistoryOrLeaveTemporaryFile() throws IOException {
        FruitHistory fruitHistory = new FruitHistory();
        fruitHistory.recordCreation("りんご", "RED", 150L);

        Path invalidPath = temporaryDirectory.resolve("history.csv");
        Files.createDirectory(invalidPath);

        assertThrows(IOException.class, () -> fruitHistory.saveCsv(invalidPath));
        assertEquals(1, fruitHistory.size());
        assertEquals(1, fruitHistory.getHistoryView("りんご").size());
        assertEquals(150L, fruitHistory.getHistoryView("りんご").get(0).weight());
        assertTrue(Files.isDirectory(invalidPath));

        try (var paths = Files.list(temporaryDirectory)) {
            List<Path> temporaryFiles = paths.filter(path -> path.getFileName().toString().endsWith(".tmp")).toList();
            assertTrue(temporaryFiles.isEmpty());
        }
    }

    @Test
    void duplicateTreeIdsDoNotReplaceExistingHistory() throws IOException {
        FruitHistory fruitHistory = new FruitHistory();
        fruitHistory.recordCreation("既存のりんご", "RED", 150L);

        String invalidCsv =
                """
                timestamp,fruitName,color,weight,taste,maturity,elapsedSeconds,treeId
                2026-09-11T00:00:00,"りんご","赤",1,"なし",UNRIPE,10,0
                2026-09-11T00:00:00,"ばなな","黄色",2,"おいしい",RIPE,120,0
                """;

        Path csvPath = temporaryDirectory.resolve("duplicate_tree_ids.csv");
        Files.writeString(csvPath, invalidCsv, StandardCharsets.UTF_8);
        IOException exception = assertThrows(IOException.class, () -> fruitHistory.loadCsv(csvPath));

        assertTrue(exception.getMessage().contains("木ID"));
        assertTrue(exception.getMessage().contains("重複"));
        assertEquals(1, fruitHistory.size());
        assertEquals(1, fruitHistory.getHistoryView("既存のりんご").size());
        assertTrue(fruitHistory.getHistoryView("りんご").isEmpty());
        assertTrue(fruitHistory.getHistoryView("ばなな").isEmpty());
    }

    @Test
    void multipleBagRecordsWithMinusOneTreeIdAreAllowed() throws IOException {
        FruitHistory fruitHistory = new FruitHistory();

        String csv =
                """
                timestamp,fruitName,color,weight,taste,maturity,elapsedSeconds,treeId
                2026-09-11T00:00:00,"りんご","赤",150,"おいしい",RIPE,0,-1
                2026-09-11T00:00:00,"ばなな","黄色",120,"おいしい",RIPE,0,-1
                """;

        Path csvPath = temporaryDirectory.resolve("multiple_bag_records.csv");
        Files.writeString(csvPath, csv, StandardCharsets.UTF_8);
        fruitHistory.loadCsv(csvPath);

        assertEquals(2, fruitHistory.size());
        assertEquals(1, fruitHistory.getHistoryView("りんご").size());
        assertEquals(1, fruitHistory.getHistoryView("ばなな").size());
    }

    @Test
    void resetCsvDeletesFileAndClearsHistory() throws IOException {
        FruitHistory fruitHistory = new FruitHistory();
        fruitHistory.recordCreation("りんご", "RED", 150L);

        Path csvPath = temporaryDirectory.resolve("fruit_history.csv");
        fruitHistory.saveCsv(csvPath);

        assertTrue(Files.exists(csvPath));
        assertEquals(1, fruitHistory.size());
        fruitHistory.resetCsv(csvPath);
        assertFalse(Files.exists(csvPath));
        assertEquals(0, fruitHistory.size());
        assertTrue(fruitHistory.viewAll().isEmpty());
    }

    @Test
    void failedCsvResetDoesNotClearHistory() throws IOException {
        FruitHistory fruitHistory = new FruitHistory();
        fruitHistory.recordCreation("りんご", "RED", 150L);

        Path resetTarget = temporaryDirectory.resolve("fruit_history.csv");
        Files.createDirectory(resetTarget);
        Path childPath = resetTarget.resolve("child.txt");
        Files.writeString(childPath, "削除を妨げる内容", StandardCharsets.UTF_8);

        assertThrows(IOException.class, () -> fruitHistory.resetCsv(resetTarget));
        assertEquals(1, fruitHistory.size());
        assertEquals(1, fruitHistory.getHistoryView("りんご").size());
        assertEquals(150L, fruitHistory.getHistoryView("りんご").get(0).weight());
        assertTrue(Files.isDirectory(resetTarget));
        assertTrue(Files.exists(childPath));
    }

    @Test
    void recordCreationRejectsLineBreakInFruitName() {
        FruitHistory fruitHistory = new FruitHistory();

        assertThrows(IllegalArgumentException.class, () -> fruitHistory.recordCreation("赤い\nりんご", "RED", 150L, "おいしい", FruitStage.RIPE, 0L, -1));
        assertEquals(0, fruitHistory.size());
        assertTrue(fruitHistory.viewAll().isEmpty());
    }

    @Test
    void recordCreationRejectsLineBreakInColor() {
        FruitHistory fruitHistory = new FruitHistory();

        assertThrows(IllegalArgumentException.class, () -> fruitHistory.recordCreation("りんご", "RE\nD", 150L, "おいしい", FruitStage.RIPE, 0L, -1));
        assertEquals(0, fruitHistory.size());
        assertTrue(fruitHistory.viewAll().isEmpty());
    }

    @Test
    void recordCreationRejectsLineBreakInTaste() {
        FruitHistory fruitHistory = new FruitHistory();

        assertThrows(IllegalArgumentException.class, () -> fruitHistory.recordCreation("りんご", "RED", 150L, "甘くて\nおいしい", FruitStage.RIPE, 0L, -1));
        assertEquals(0, fruitHistory.size());
        assertTrue(fruitHistory.viewAll().isEmpty());
    }

    @Test
    void consecutiveQuotesSurviveSaveAndLoad() throws IOException {
        FruitHistory savedHistory = new FruitHistory();
        savedHistory.recordCreation("甘い\"\"りんご", "赤\"\"金", 150L, "蜜\"\"入り", FruitStage.RIPE, 0L, -1);

        Path csvPath = temporaryDirectory.resolve("consecutive_quotes.csv");
        savedHistory.saveCsv(csvPath);
        FruitHistory loadedHistory = new FruitHistory();
        loadedHistory.loadCsv(csvPath);
        List<FruitRecord> records = loadedHistory.getHistoryView("甘い\"\"りんご");

        assertEquals(1, records.size());

        FruitRecord record = records.get(0);
        assertEquals("甘い\"\"りんご", record.fruitName());
        assertEquals("赤\"\"金", record.color());
        assertEquals("蜜\"\"入り", record.taste());
    }

    @Test
    void getHistoryViewCannotBeModified() {
        FruitHistory fruitHistory = new FruitHistory();
        fruitHistory.recordCreation("りんご", "RED", 150L);
        List<FruitRecord> records = fruitHistory.getHistoryView("りんご");

        assertThrows(UnsupportedOperationException.class, records::clear);
        assertEquals(1, fruitHistory.size());
        assertEquals(1, fruitHistory.getHistoryView("りんご").size());
    }

    @Test
    void viewAllMapCannotBeModified() {
        FruitHistory fruitHistory = new FruitHistory();
        fruitHistory.recordCreation("りんご", "RED", 150L);
        Map<String, List<FruitRecord>> all = fruitHistory.viewAll();

        assertThrows(UnsupportedOperationException.class, () -> all.put("ばなな", List.of()));
        assertEquals(1, fruitHistory.size());
        assertFalse(fruitHistory.viewAll().containsKey("ばなな"));
    }

    @Test
    void viewAllNestedListCannotBeModified() {
        FruitHistory fruitHistory = new FruitHistory();
        fruitHistory.recordCreation("りんご", "RED", 150L);
        Map<String, List<FruitRecord>> all = fruitHistory.viewAll();
        List<FruitRecord> apples = all.get("りんご");

        assertThrows(UnsupportedOperationException.class, apples::clear);
        assertEquals(1, fruitHistory.size());
        assertEquals(1, fruitHistory.getHistoryView("りんご").size());
    }

    @Test
    void getHistoryViewIsSnapshot() {
        FruitHistory fruitHistory = new FruitHistory();
        fruitHistory.recordCreation("りんご", "RED", 150L);
        List<FruitRecord> snapshot = fruitHistory.getHistoryView("りんご");
        fruitHistory.recordCreation("りんご", "GREEN", 100L);

        assertEquals(1, snapshot.size());
        assertEquals(2, fruitHistory.getHistoryView("りんご").size());
    }

    @Test
    void viewAllIsSnapshot() {
        FruitHistory fruitHistory = new FruitHistory();
        fruitHistory.recordCreation("りんご", "RED", 150L);
        Map<String, List<FruitRecord>> snapshot = fruitHistory.viewAll();
        fruitHistory.recordCreation("りんご", "GREEN", 100L);
        fruitHistory.recordCreation("ばなな", "YELLOW", 120L);

        assertEquals(1, snapshot.size());
        assertTrue(snapshot.containsKey("りんご"));
        assertFalse(snapshot.containsKey("ばなな"));
        assertEquals(1, snapshot.get("りんご").size());
        assertEquals(3, fruitHistory.size());
    }

    @Test
    void trailingCharactersAfterQuotedFieldDoNotReplaceHistory() throws IOException {
        FruitHistory fruitHistory = new FruitHistory();
        fruitHistory.recordCreation("既存のりんご", "RED", 150L);

        String invalidCsv =
                """
                        timestamp,fruitName,color,weight,taste,maturity,elapsedSeconds,treeId
                        2026-09-11T00:00:00,"ばなな","黄色",120,\
                        "おいしい",RIPE,0,"-1"  \s
                        """;

        Path csvPath = temporaryDirectory.resolve("trailing_characters.csv");
        Files.writeString(csvPath, invalidCsv, StandardCharsets.UTF_8);
        IOException exception = assertThrows(IOException.class, () -> fruitHistory.loadCsv(csvPath));

        assertTrue(exception.getMessage().contains("終了引用符"));
        assertEquals(1, fruitHistory.size());
        assertEquals(1, fruitHistory.getHistoryView("既存のりんご").size());
        assertTrue(fruitHistory.getHistoryView("ばなな").isEmpty());
    }

    @Test
    void getFruitNamesSnapshotReturnsUniqueNamesInInsertionOrder() {
        FruitHistory fruitHistory = new FruitHistory();
        fruitHistory.recordCreation("りんご", "赤", 150L);
        fruitHistory.recordCreation("りんご", "緑", 140L);
        fruitHistory.recordCreation("ばなな", "黄色", 120L);
        List<String> fruitNames = fruitHistory.getFruitNamesSnapshot();

        assertEquals(List.of("りんご", "ばなな"), fruitNames);
    }

    @Test
    void getFruitNamesSnapshotCannotBeModified() {
        FruitHistory fruitHistory = new FruitHistory();
        fruitHistory.recordCreation("りんご", "赤", 150L);
        List<String> fruitNames = fruitHistory.getFruitNamesSnapshot();

        assertThrows(UnsupportedOperationException.class, () -> fruitNames.add("ばなな"));
        assertEquals(List.of("りんご"), fruitHistory.getFruitNamesSnapshot());
    }

    @Test
    void getFruitNamesSnapshotDoesNotChangeAfterCreation() {
        FruitHistory fruitHistory = new FruitHistory();
        fruitHistory.recordCreation("りんご", "赤", 150L);
        List<String> snapshot = fruitHistory.getFruitNamesSnapshot();
        fruitHistory.recordCreation("ばなな", "黄色", 120L);

        assertEquals(List.of("りんご"), snapshot);
        assertEquals(List.of("りんご", "ばなな"), fruitHistory.getFruitNamesSnapshot());
    }

    @Test
    void loadedFruitNamesAreAvailableAsUniqueSnapshot() throws IOException {
        String csv =
                """
                timestamp,fruitName,color,weight,taste,maturity,elapsedSeconds,treeId
                2026-09-11T00:00:00,"りんご","赤",150,"おいしい",RIPE,0,-1
                2026-09-11T00:00:00,"りんご","赤",140,"おいしい",RIPE,0,-1
                2026-09-11T00:00:00,"ばなな","黄色",120,"おいしい",RIPE,0,-1
                """;

        Path csvPath = temporaryDirectory.resolve("fruit_names.csv");
        Files.writeString(csvPath, csv, StandardCharsets.UTF_8);
        FruitHistory fruitHistory = new FruitHistory();
        fruitHistory.loadCsv(csvPath);

        assertEquals(List.of("りんご", "ばなな"), fruitHistory.getFruitNamesSnapshot());
        assertEquals(3, fruitHistory.size());
    }

    @Test
    void replaceLatestBagRecordReturnsTrueWhenReplaced() {
        FruitHistory fruitHistory = new FruitHistory();
        fruitHistory.recordCreation("りんご", "赤", 150L);
        FruitRecord replacement = new FruitRecord("りんご", "赤", 100L, "", FruitStage.RIPE, 0L, -1);
        boolean replaced = fruitHistory.replaceLatestBagRecord("りんご", replacement);

        assertTrue(replaced);
        assertEquals(100L, fruitHistory.getHistoryView("りんご").get(0).weight());
    }

    @Test
    void replaceLatestBagRecordReturnsFalseWhenFruitDoesNotExist() {
        FruitHistory fruitHistory = new FruitHistory();
        FruitRecord replacement = new FruitRecord("りんご", "赤", 100L, "", FruitStage.RIPE, 0L, -1);
        boolean replaced = fruitHistory.replaceLatestBagRecord("りんご", replacement);

        assertFalse(replaced);
        assertEquals(0, fruitHistory.size());
    }

    @Test
    void replaceLatestBagRecordReturnsFalseWhenOnlyTreeRecordExists() {
        FruitHistory fruitHistory = new FruitHistory();
        fruitHistory.upsertTreeState(0, "りんご", "赤", 1L, "おいしい", FruitStage.RIPE, 100L);
        FruitRecord replacement = new FruitRecord("りんご", "赤", 100L, "", FruitStage.RIPE, 0L, -1);
        boolean replaced = fruitHistory.replaceLatestBagRecord("りんご", replacement);

        assertFalse(replaced);
        FruitRecord treeRecord = fruitHistory.getHistoryView("りんご").get(0);
        assertEquals(0, treeRecord.treeId());
        assertEquals(1L, treeRecord.weight());
    }

    @Test
    void removeLatestBagRecordReturnsTrueWhenRemoved() {
        FruitHistory fruitHistory = new FruitHistory();
        fruitHistory.recordCreation("りんご", "赤", 150L);

        boolean removed = fruitHistory.removeLatestBagRecord("りんご");
        assertTrue(removed);
        assertEquals(0, fruitHistory.size());
        assertTrue(fruitHistory.getHistoryView("りんご").isEmpty());
    }

    @Test
    void removeLatestBagRecordReturnsFalseWhenFruitDoesNotExist() {
        FruitHistory fruitHistory = new FruitHistory();
        boolean removed = fruitHistory.removeLatestBagRecord("りんご");

        assertFalse(removed);
        assertEquals(0, fruitHistory.size());
    }

    @Test
    void removeLatestBagRecordReturnsFalseWhenOnlyTreeRecordExists() {
        FruitHistory fruitHistory = new FruitHistory();
        fruitHistory.upsertTreeState(0, "りんご", "赤", 1L, "なし", FruitStage.UNRIPE, 30L);

        boolean removed = fruitHistory.removeLatestBagRecord("りんご");
        assertFalse(removed);
        assertEquals(1, fruitHistory.size());
        FruitRecord remaining = fruitHistory.getHistoryView("りんご").get(0);
        assertEquals(0, remaining.treeId());
    }

    @Test
    void removeLatestBagRecordRemovesOnlyLatestBagRecord() {
        FruitHistory fruitHistory = new FruitHistory();
        fruitHistory.recordCreation("りんご", "赤", 150L);
        fruitHistory.recordCreation("りんご", "緑", 100L);

        boolean removed = fruitHistory.removeLatestBagRecord("りんご");
        assertTrue(removed);
        List<FruitRecord> records = fruitHistory.getHistoryView("りんご");
        assertEquals(1, records.size());
        assertEquals(150L, records.get(0).weight());
        assertEquals("赤", records.get(0).color());
    }

    @Test
    void recordCreationTrimsFruitName() {
        FruitHistory fruitHistory = new FruitHistory();
        fruitHistory.recordCreation("りんご", "赤", 150L);
        fruitHistory.recordCreation("  りんご  ", "緑", 100L);

        assertEquals(List.of("りんご"), fruitHistory.getFruitNamesSnapshot());
        assertEquals(2, fruitHistory.getHistoryView("りんご").size());
        assertTrue(fruitHistory.getHistoryView("  りんご  ").isEmpty());
    }

    @Test
    void loadCsvReturnsFalseWhenFileDoesNotExist() throws IOException {
        FruitHistory fruitHistory = new FruitHistory();
        fruitHistory.recordCreation("りんご", "赤", 150L);
        Path missingPath = temporaryDirectory.resolve("missing.csv");
        boolean loaded = fruitHistory.loadCsv(missingPath);

        assertFalse(loaded);
        assertEquals(1, fruitHistory.size());
        assertEquals(1, fruitHistory.getHistoryView("りんご").size());
    }
}