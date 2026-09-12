package com.raku.fruitGame.fruit.game;

import com.raku.fruitGame.fruit.functionalClass.utility.FruitHistory;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

public class MessageConsoleDialogTest {
    @TempDir
    Path temporaryDirectory;

    @Contract("_ -> new")
    private @NotNull MessageConsoleDialog createSilentDialog(FruitHistory fruitHistory) {
        return new MessageConsoleDialog(null, fruitHistory, ignored -> {}, temporaryDirectory.resolve("fruit_history.csv"));
    }

    @Test
    void cancelDuringNewFruitInputDoesNotCreateFruitOrFertilizer() {
        FruitHistory fruitHistory = new FruitHistory();
        MessageConsoleDialog dialog = new MessageConsoleDialog(null, fruitHistory);

        try {
            dialog.executeCommand("eat /new");
            dialog.executeCommand("add");
            dialog.executeCommand("cancel");

            assertEquals(0, fruitHistory.size());
            assertTrue(fruitHistory.getHistoryView("肥料").isEmpty());

            dialog.executeCommand("help");
            assertEquals(0, fruitHistory.size());
        } finally {
            dialog.dispose();
        }
    }

    @Test
    void cancelAfterEatingStartsAddsFertilizer() {
        FruitHistory fruitHistory = new FruitHistory();
        fruitHistory.recordCreation("りんご", "赤", 150L);

        MessageConsoleDialog dialog = new MessageConsoleDialog(null, fruitHistory);

        try {
            dialog.executeCommand("eat /in_bag");
            dialog.executeCommand("0");
            dialog.executeCommand("cancel");

            assertEquals(1, fruitHistory.getHistoryView("りんご").size());
            assertEquals(1, fruitHistory.getHistoryView("肥料").size());
        } finally {
            dialog.dispose();
        }
    }

    @Test
    void normalCommandWorksAfterPendingInputIsCancelled() {
        FruitHistory fruitHistory = new FruitHistory();
        MessageConsoleDialog dialog = new MessageConsoleDialog(null, fruitHistory);

        try {
            dialog.executeCommand("eat /new");
            dialog.executeCommand("add");
            dialog.executeCommand("cancel");
            dialog.executeCommand("add りんご 赤 150");

            assertEquals(1, fruitHistory.size());
            assertEquals(1, fruitHistory.getHistoryView("りんご").size());
            assertTrue(fruitHistory.getHistoryView("肥料").isEmpty());
        } finally {
            dialog.dispose();
        }
    }

    @Test
    void resetCsvCanBeCancelledWithNo() {
        FruitHistory fruitHistory = new FruitHistory();
        fruitHistory.recordCreation("りんご", "赤", 150L);
        MessageConsoleDialog dialog = new MessageConsoleDialog(null, fruitHistory);

        try {
            dialog.executeCommand("resetcsv");
            dialog.executeCommand("no");
            assertEquals(1, fruitHistory.size());

            dialog.executeCommand("yes");
            assertEquals(1, fruitHistory.size());
        } finally {
            dialog.dispose();
        }
    }

    @Test
    void normalCommandIsNotExecutedDuringResetConfirmation() {
        FruitHistory fruitHistory = new FruitHistory();
        MessageConsoleDialog dialog = new MessageConsoleDialog(null, fruitHistory);

        try {
            dialog.executeCommand("resetcsv");
            dialog.executeCommand("add りんご 赤 150");
            assertEquals(0, fruitHistory.size());

            dialog.executeCommand("no");
            dialog.executeCommand("add りんご 赤 150");
            assertEquals(1, fruitHistory.size());
        } finally {
            dialog.dispose();
        }
    }

    @Test
    void invalidCommandDuringEatingDoesNotChangeHistory() {
        FruitHistory fruitHistory = new FruitHistory();
        fruitHistory.recordCreation("りんご", "赤", 150L);
        MessageConsoleDialog dialog = new MessageConsoleDialog(null, fruitHistory);

        try {
            dialog.executeCommand("eat /in_bag");
            dialog.executeCommand("0");
            dialog.executeCommand("おおお");
            assertEquals(1, fruitHistory.getHistoryView("りんご").size());
            assertEquals(150L, fruitHistory.getHistoryView("りんご").get(0).weight());

            assertTrue(fruitHistory.getHistoryView("肥料").isEmpty());
            dialog.executeCommand("50");
            assertEquals(100L, fruitHistory.getHistoryView("りんご").get(0).weight());
        } finally {
            dialog.dispose();
        }
    }

    @Test
    void addRejectsExtraArguments() {
        FruitHistory fruitHistory = new FruitHistory();
        MessageConsoleDialog dialog = new MessageConsoleDialog(null, fruitHistory);

        try {
            dialog.executeCommand("add りんご 赤 150 余分");
            assertEquals(0, fruitHistory.size());
            assertTrue(fruitHistory.getHistoryView("りんご").isEmpty());
        } finally {
            dialog.dispose();
        }
    }

    @Test
    void typingInvokesTypeTickPlayer() throws Exception {
        FruitHistory fruitHistory = new FruitHistory();
        List<Character> playedCharacters = new ArrayList<>();
        MessageConsoleDialog dialog = new MessageConsoleDialog(null, fruitHistory, playedCharacters::add, temporaryDirectory);

        try {
            dialog.appendSystem("abc");
            Thread.sleep(150L);
            assertFalse(playedCharacters.isEmpty());
        } finally {
            dialog.dispose();
        }
    }
}