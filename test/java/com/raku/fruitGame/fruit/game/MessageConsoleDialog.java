package com.raku.fruitGame.fruit.game;

import com.raku.fruitGame.fruit.functionalClass.FruitRecord;
import com.raku.fruitGame.fruit.functionalClass.utility.FruitHistory;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import javax.swing.*;
import javax.swing.Timer;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.io.IOException;
import java.nio.file.Path;
import java.util.*;
import java.util.List;
import java.util.Queue;
import java.util.function.Consumer;

/**
 * message_icon から開くメッセージフレーム。
 *
 * <p>入力欄とログ欄を持ち、CSV の読み書きや履歴表示などを GUI 上で行えます。</p>
 */
public class MessageConsoleDialog extends JDialog {
    /**
     * 現在のゲームで使用している果物履歴です。
     * <p>
     * MessageConsoleDialog自身が新しいFruitHistoryを生成すると、
     * BackgroundやInventoryDialogが使用している履歴とは
     * 別の履歴になってしまいます。
     * <p>
     * そのため、ゲーム側で一度だけ生成されたFruitHistoryを
     * コンストラクタから受け取り、同じインスタンスを共有します。
     */
    private final @NotNull FruitHistory fruitHistory;
    private final Path csvPath;
    private static final String MESSAGE_FRAME = "assets/fruitGame/textures/misc/message_frame.png";
    private static final Path DEFAULT_CSV_PATH = Path.of("fruit_history.csv");
    private final Consumer<Character> typeTickPlayer;
    private final JTextArea outputArea;
    private final JTextField inputField;
    private final Timer typeTimer;
    private final Queue<String> pendingSystemLines = new ArrayDeque<>();
    private @NotNull String currentTypingLine = "";
    private int currentTypingIndex;
    private boolean typing;
    private @Nullable EatSession eatSession;
    private @Nullable EatNewDraft eatNewDraft;
    private @NotNull List<BagChoice> bagChoices = List.of();
    private @NotNull PendingAction pendingAction = PendingAction.NONE;
    private boolean asked = false;

    private enum PendingAction {
        NONE,
        SELECT_BAG_INDEX,
        NEW_MODE,
        NEW_NAME,
        NEW_COLOR,
        NEW_WEIGHT,
        NEW_TASTE,
        NEW_MATURITY,
        NEW_ELAPSED
    }

    private static final class EatSession {
        private final String fruitName;
        private long remainingWeight;

        private EatSession(String fruitName, long remainingWeight) {
            this.fruitName = fruitName;
            this.remainingWeight = remainingWeight;
        }
    }

    private static final class EatNewDraft {
        private boolean full;
        private @Nullable String name;
        private String color;
        private long weight;
        private String taste = "おいしい";
        private FruitStage maturity = FruitStage.RIPE;
        private long elapsedSeconds;
    }

    private record BagChoice(int index, String fruitName, String color, long weight, String taste, int quantity) {
    }

    public MessageConsoleDialog(JFrame owner, @NotNull FruitHistory fruitHistory) {
        this(owner, fruitHistory, SoundPlayer::playTypeTick, DEFAULT_CSV_PATH);
    }

    /**
     * メッセージコンソールを生成します。
     *
     * @param owner        このダイアログを所有するゲームのJFrameです。
     * @param fruitHistory 現在のゲームで共有している果物履歴です。
     *                     Backgroundなどが使用しているものと同じインスタンスを
     *                     呼び出し側から受け取ります。
     */
    MessageConsoleDialog(JFrame owner, @NotNull FruitHistory fruitHistory, @NotNull Consumer<Character> typeTickPlayer, @NotNull Path csvPath) {
        super(owner, "Message Frame", false);
        this.fruitHistory = Objects.requireNonNull(fruitHistory, "fruitHistory");
        this.typeTickPlayer = Objects.requireNonNull(typeTickPlayer, "typeTickPlayer");
        this.csvPath = Objects.requireNonNull(csvPath, "csvPath");

        setDefaultCloseOperation(JDialog.HIDE_ON_CLOSE);
        setUndecorated(true);
        setSize(760, 500);
        setLocationRelativeTo(owner);

        outputArea = createOutputArea();
        inputField = createInputField();
        typeTimer = new Timer(24, ignored -> onTypeTick());

        JPanel root = new MessageFramePanel();
        root.setLayout(new BorderLayout(8, 8));
        root.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        JScrollPane scrollPane = new JScrollPane(outputArea);
        scrollPane.setOpaque(false);
        scrollPane.getViewport().setOpaque(false);
        scrollPane.setBorder(BorderFactory.createEmptyBorder());

        root.add(scrollPane, BorderLayout.CENTER);
        root.add(inputField, BorderLayout.SOUTH);

        setContentPane(root);

        getRootPane().getInputMap(JPanel.WHEN_IN_FOCUSED_WINDOW)
                .put(KeyStroke.getKeyStroke("ESCAPE"), "clear-message-log");
        getRootPane().getActionMap().put("clear-message-log",
                new AbstractAction() {
                    @Override
                    public void actionPerformed(ActionEvent e) {
                        clearOutputLog();
                    }
                });

        appendSystem("message_frame を開きました。help でコマンド一覧を表示します。");
    }

    public void showAteLog(@Nullable String fruitName) {
        setVisible(true);
        appendSystem((fruitName == null ? "アイテム" : fruitName) + "を食べた！");
    }

    public void appendExternalSystemLog(@Nullable String message) {
        appendSystem(message == null ? "" : message);
    }

    private @NotNull JTextArea createOutputArea() {
        JTextArea area = new JTextArea();
        area.setEditable(false);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setOpaque(false);
        area.setForeground(new Color(245, 245, 245));
        area.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 14));
        return area;
    }

    private @NotNull JTextField createInputField() {
        JTextField field = new JTextField();
        field.setOpaque(true);
        field.setBackground(new Color(255, 255, 255, 230));
        field.setForeground(new Color(20, 20, 20));
        field.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(120, 120, 120)),
                BorderFactory.createEmptyBorder(6, 8, 6, 8)
        ));

        field.addActionListener(this::onSubmit);
        field.getInputMap().put(KeyStroke.getKeyStroke("ESCAPE"), "clear-input");
        field.getActionMap().put("clear-input", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                clearOutputLog();
            }
        });
        return field;
    }

    public void onSubmit(ActionEvent event) {
        String raw = inputField.getText();
        if (raw == null) {
            return;
        }
        String command = raw.trim();
        if (command.isEmpty()) {
            return;
        }

        appendUser(command);
        inputField.setText("");
        executeCommand(command);
    }

    public void executeCommand(@NotNull String command) {
        try {
            if (asked) {
                handleResetConfirmation(command);
                return;
            }
            if (command.equalsIgnoreCase("cancel")) {
                if (eatSession != null) {
                    addFertilizerAndCancelSession();
                    return;
                }

                if (pendingAction != PendingAction.NONE) {
                    cancelPendingAction();
                    return;
                }
            }
            if (handleEatPending(command)) return;

            if (eatSession != null) {
                if (!isStrictInteger(command)) {
                    appendError("食べる量を整数で入力するか、cancelを入力してください。");
                    return;
                }
                eatCurrentFruit(Long.parseLong(command));
                return;
            }

            String[] parts = command.split("\\s+");
            String op = parts[0].toLowerCase(Locale.ROOT);

            switch (op) {
                case "help" -> executeHelpCommand();
                case "clear" -> clearOutputLog();
                case "exit" -> hideDialog();
                case "list" -> executeListCommand(parts);
                case "listall" -> executeListAllCommand();
                case "add" -> executeAddCommand(parts);
                case "addfull" -> executeAddFullCommand(parts);
                case "eat" -> executeEatCommand(parts);
                case "loadcsv" -> executeLoadCsvCommand();
                case "savecsv" -> executeSaveCsvCommand();
                case "resetcsv" -> beginResetConfirmation();
                default -> appendError("不明なコマンドです: " + op + " (help 参照)");
            }
        } catch (NumberFormatException exception) {
            appendError("数値の入力形式が不正です。");
            System.err.println("MessageConsoleDialogで数値変換に失敗しました: " + exception.getMessage());
            exception.printStackTrace();
        } catch (IllegalArgumentException exception) {
            appendError("入力エラー: " + exception.getMessage());
            System.err.println("MessageConsoleDialogで入力検証に失敗しました: " + exception.getMessage());
            exception.printStackTrace();
        } catch (IOException exception) {
            appendError("CSV 処理エラー: " + exception.getMessage());
            System.err.println("MessageConsoleDialogでCSV処理に失敗しました: " + exception.getMessage());
            exception.printStackTrace();
        }
    }

    private void executeHelpCommand() {
        appendSystem("help: コマンド一覧");
        appendSystem("list <name> : 指定果物の履歴表示");
        appendSystem("listall : 全履歴表示");
        appendSystem("add <name> <color> <weight> : 履歴1件追加");
        appendSystem("addfull <name> <color> <weight> <taste> <maturity> <elapsedSec> [treeId]");
        appendSystem("eat /in_bag : バッグから食べる果物を選択");
        appendSystem("eat /new : 新しく果物を作って食べる");
        appendSystem("cancel : eat中断");
        appendSystem("exit : message_frame を閉じる");
        appendSystem("loadCsv : fruit_history.csv 読み込み");
        appendSystem("saveCsv : fruit_history.csv 保存");
        appendSystem("resetCsv : fruit_history.csv リセット");
        appendSystem("clear : ログ消去");
    }

    private void executeListCommand(String @NotNull [] parts) {
        if (parts.length != 2) {
            appendError("使い方: list <name>");
            return;
        }

        String fruitName = parts[1];
        List<FruitRecord> records = fruitHistory.getHistoryView(fruitName);

        if (records.isEmpty()) {
            appendSystem("履歴なし: " + fruitName);
            return;
        }

        appendSystem("-- " + fruitName + " の履歴 --");
        for (FruitRecord record : records)
            appendSystem(record.fruitName() + " / " + record.color() + " / " + record.weight() + "g / " + record.maturity() + " / tree=" + record.treeId());
    }

    private void executeListAllCommand() {
        Map<String, List<FruitRecord>> all = fruitHistory.viewAll();
        if (all.isEmpty()) {
            appendSystem("履歴は空です。");
            return;
        }
        appendSystem("-- 全履歴 --");
        for (Map.Entry<String, List<FruitRecord>> entry : all.entrySet()) {
            appendSystem("[" + entry.getKey() + "]");
            for (FruitRecord record : entry.getValue()) {
                appendSystem("  " + record.color() + " / " + record.weight() + "g / "
                        + record.maturity() + " / tree=" + record.treeId());
            }
        }
    }

    private void executeAddCommand(String @NotNull [] parts) {
        if (parts.length != 4) {
            appendError("使い方: add <name> <color> <weight>");
            return;
        }

        if (isFertilizer(parts[1])) {
            appendError("肥料は add/addfull では生成できません。" + " cancel で追加されます。");
            return;
        }

        fruitHistory.recordCreationFromText(parts[1], parts[2], parts[3], "", "RIPE", "0", "-1");
        persistCsvQuietly();
        appendSystem("追加しました: " + parts[1] + ", " + parts[2] + ", " + parts[3] + "g");
    }

    private void executeAddFullCommand(String @NotNull [] parts) {
        if (parts.length != 7 && parts.length != 8) {
            appendError("使い方: addfull <name> <color> <weight> <taste> <maturity> <elapsedSec> [treeId]");
            return;
        }

        String name = parts[1];

        if (isFertilizer(name)) {
            appendError("肥料はadd/addfullでは生成できません。cancelで追加されます。");
            return;
        }
        String treeId = parts.length == 8 ? parts[7] : "-1";
        fruitHistory.recordCreationFromText(name, parts[2], parts[3], parts[4], parts[5], parts[6], treeId);
        persistCsvQuietly();
        appendSystem("追加しました: " + name + " / " + parts[5] + " / tree=" + treeId);
    }

    private void executeLoadCsvCommand() throws IOException {
        boolean loaded = fruitHistory.loadCsv(csvPath);

        if (loaded) appendSystem("読み込み完了: " + csvPath.toAbsolutePath());
        else appendSystem("CSVファイルが存在しないため、読み込みませんでした: " + csvPath.toAbsolutePath());
    }

    private void executeSaveCsvCommand() throws IOException {
        fruitHistory.saveCsv(csvPath);

        appendSystem("保存完了: " + csvPath.toAbsolutePath());
    }

    private void beginResetConfirmation() {
        appendSystem("本当にリセットしますか。実行する場合はyes、中止する場合はnoを入力してください。");

        asked = true;
        inputField.requestFocusInWindow();
    }

    private void executeEatCommand(String @NotNull [] parts) {
        if (parts.length != 2) {
            appendError("使い方: eat /in_bag または eat /new");
            return;
        }

        if ("/in_bag".equalsIgnoreCase(parts[1])) beginEatFromBag();
        else if ("/new".equalsIgnoreCase(parts[1])) beginEatNewWizard();
        else appendError("使い方: eat /in_bag または eat /new");
    }

    private boolean handleEatPending(@NotNull String command) {
        if (pendingAction == PendingAction.NONE) {
            return false;
        }
        switch (pendingAction) {
            case SELECT_BAG_INDEX -> {
                if (!isStrictInteger(command)) {
                    appendError("バッグの番号を整数で入力してください。");
                    return true;
                }
                int index = Integer.parseInt(command);
                for (BagChoice choice : bagChoices) {
                    if (choice.index == index) {
                        if (isFertilizer(choice.fruitName)) {
                            appendError("肥料は食べられません。別の番号を選んでください。");
                            return true;
                        }
                        eatSession = new EatSession(choice.fruitName, choice.weight);
                        pendingAction = PendingAction.NONE;
                        appendSystem(choice.fruitName + " を食べ始めました。数値(g)を入力してください。cancel で中断できます。");
                        return true;
                    }
                }
                appendError("有効な番号を入力してください。");
                return true;
            }
            case NEW_MODE -> {
                if (command.equalsIgnoreCase("add")) {
                    eatNewDraft = new EatNewDraft();
                    eatNewDraft.full = false;
                    pendingAction = PendingAction.NEW_NAME;
                    appendSystem("新規果物名を入力してください。");
                    return true;
                }
                if (command.equalsIgnoreCase("addfull")) {
                    eatNewDraft = new EatNewDraft();
                    eatNewDraft.full = true;
                    pendingAction = PendingAction.NEW_NAME;
                    appendSystem("新規果物名を入力してください。");
                    return true;
                }
                appendError("add または addfull を入力してください。");
                return true;
            }
            case NEW_NAME -> {
                if (isFertilizer(command)) {
                    appendError("肥料は eat /new では作れません。");
                    return true;
                }
                Objects.requireNonNull(eatNewDraft).name = command;
                pendingAction = PendingAction.NEW_COLOR;
                appendSystem("色を入力してください。");
                return true;
            }
            case NEW_COLOR -> {
                Objects.requireNonNull(eatNewDraft).color = command;
                pendingAction = PendingAction.NEW_WEIGHT;
                appendSystem("重さ(g)を入力してください。");
                return true;
            }
            case NEW_WEIGHT -> {
                if (!isStrictInteger(command)) {
                    appendError("重さは整数で入力してください。");
                    return true;
                }
                Objects.requireNonNull(eatNewDraft).weight = Long.parseLong(command);
                if (eatNewDraft.weight <= 0L) {
                    appendError("重さは1以上で入力してください。");
                    return true;
                }
                if (!eatNewDraft.full) {
                    finishNewEatDraft();
                    return true;
                }
                pendingAction = PendingAction.NEW_TASTE;
                appendSystem("味を入力してください。");
                return true;
            }
            case NEW_TASTE -> {
                Objects.requireNonNull(eatNewDraft).taste = command;
                pendingAction = PendingAction.NEW_MATURITY;
                appendSystem("熟成度を入力してください。");
                return true;
            }
            case NEW_MATURITY -> {
                Objects.requireNonNull(eatNewDraft).maturity = command.transform(FruitStage::fromString);
                pendingAction = PendingAction.NEW_ELAPSED;
                appendSystem("経過秒(elapsedSec)を入力してください。");
                return true;
            }
            case NEW_ELAPSED -> {
                if (!isStrictInteger(command)) {
                    appendError("elapsedSec は整数で入力してください。");
                    return true;
                }
                Objects.requireNonNull(eatNewDraft).elapsedSeconds = Long.parseLong(command);
                finishNewEatDraft();
                return true;
            }
        }
        return false;
    }

    private void handleResetConfirmation(@NotNull String command) throws IOException {
        if (command.equalsIgnoreCase("yes")) {
            fruitHistory.resetCsv(csvPath);
            asked = false;
            appendSystem("リセットを完了しました。: " + csvPath.toAbsolutePath());
            return;
        }

        if (command.equalsIgnoreCase("no") || command.equalsIgnoreCase("cancel")) {
            asked = false;
            appendSystem("リセットを中止しました。");
            return;
        }
        appendError("yes または no を入力してください。");
    }

    private void beginEatFromBag() {
        bagChoices = collectBagChoices();
        if (bagChoices.isEmpty()) {
            appendSystem("バッグに食べられる果物がありません。");
            return;
        }
        appendSystem("-- バッグ一覧 --");
        for (BagChoice choice : bagChoices) {
            appendSystem("[" + choice.index + "] " + choice.fruitName + " / x" + choice.quantity + " / "
                    + choice.color + " / " + choice.weight + "g / " + choice.taste);
        }
        appendSystem("食べたい番号を入力してください。");
        pendingAction = PendingAction.SELECT_BAG_INDEX;
    }

    private void beginEatNewWizard() {
        eatNewDraft = null;
        pendingAction = PendingAction.NEW_MODE;
        appendSystem("add か addfull を入力してください。(eat /new 用)");
    }

    private void finishNewEatDraft() {
        if (eatNewDraft == null) {
            pendingAction = PendingAction.NONE;
            return;
        }
        fruitHistory.recordCreation(
                eatNewDraft.name,
                eatNewDraft.color,
                eatNewDraft.weight,
                eatNewDraft.taste,
                eatNewDraft.maturity,
                eatNewDraft.elapsedSeconds,
                -1
        );
        persistCsvQuietly();

        eatSession = new EatSession(eatNewDraft.name, eatNewDraft.weight);
        pendingAction = PendingAction.NONE;
        appendSystem(eatNewDraft.name + " を作成して食べ始めました。数値(g)を入力してください。cancel で中断できます。");
    }

    private void eatCurrentFruit(long amount) {
        if (eatSession == null) {
            appendError("先に eat /in_bag または eat /new を実行してください。");
            return;
        }

        if (amount <= 0L) {
            appendError("食べる量は1以上で入力してください。");
            return;
        }

        long newRemainingWeight = eatSession.remainingWeight - amount;

        if (newRemainingWeight <= 0L) {
            boolean removed = fruitHistory.removeLatestBagRecord(eatSession.fruitName);

            if (!removed) {
                appendError("食べている果物をバッグから削除できませんでした。");
                System.err.println("バッグ記録の削除に失敗しました。果物名: " + eatSession.fruitName);
                return;
            }
            persistCsvQuietly();
            appendSystem(eatSession.fruitName + " を食べきりました。バッグから削除しました。");
            eatSession = null;
            return;
        }
        FruitRecord latest = fruitHistory.findLatestBagRecord(eatSession.fruitName);

        if (latest == null) {
            appendError("食べている果物のバッグ記録が見つかりません。");
            System.err.println("バッグ記録が見つかりません。果物名: " + eatSession.fruitName);
            return;
        }
        FruitRecord replacement = new FruitRecord(latest.fruitName(), latest.color(), newRemainingWeight, latest.taste(), latest.maturity(), latest.elapsedSeconds(), latest.treeId());
        boolean replaced = fruitHistory.replaceLatestBagRecord(eatSession.fruitName, replacement);

        if (!replaced) {
            appendError("果物の残量を更新できませんでした。");
            System.err.println("バッグ記録の置換に失敗しました。果物名: " + eatSession.fruitName);
            return;
        }
        eatSession.remainingWeight = newRemainingWeight;
        persistCsvQuietly();
        appendSystem(eatSession.fruitName + " の残りは " + eatSession.remainingWeight + "g です。");
    }


    private void addFertilizerAndCancelSession() {
        fruitHistory.recordCreation("肥料", "茶色", 1L, "不明", FruitStage.EMPTY, 0L, -1);
        persistCsvQuietly();
        appendSystem("eat を中断しました。バッグに肥料を追加しました。");
        eatSession = null;
        pendingAction = PendingAction.NONE;
        eatNewDraft = null;
        bagChoices = List.of();
    }

    private @NotNull List<BagChoice> collectBagChoices() {
        List<BagChoice> out = new ArrayList<>();
        int idx = 0;
        for (Map.Entry<String, List<FruitRecord>> entry : fruitHistory.viewAll().entrySet()) {
            String fruitName = entry.getKey();
            List<FruitRecord> list = entry.getValue();
            int qty = 0;
            FruitRecord latest = null;
            for (FruitRecord record : list) {
                if (record.treeId() < 0) {
                    qty++;
                    latest = record;
                }
            }
            if (qty <= 0) {
                continue;
            }
            out.add(new BagChoice(idx++, fruitName, latest.color(), latest.weight(), latest.taste(), qty));
        }
        return out;
    }

    @SuppressWarnings("BooleanMethodIsAlwaysInverted")
    private static boolean isStrictInteger(@Nullable String text) {
        if (text == null) {
            return false;
        }
        return text.matches("-?\\d+");
    }

    private void persistCsvQuietly() {
        try {
            fruitHistory.saveCsv(csvPath);
        } catch (IOException exception) {
            appendError("履歴を保存できませんでした。");
            System.err.println("FruitHistoryの保存に失敗しました。保存先: " + csvPath.toAbsolutePath());
            exception.printStackTrace();
        }
    }

    private static boolean isFertilizer(@Nullable String name) {
        if (name == null) {
            return false;
        }
        String n = name.toLowerCase(Locale.ROOT);
        return n.contains("肥料") || n.contains("fertilizer");
    }

    private void appendUser(String text) {
        finishCurrentTypingLineImmediately();
        appendLineImmediate("[you] " + text);
        startTypingIfNeeded();
    }

    public void appendSystem(String text) {
        enqueueSystemLine("[system] " + text);
    }

    private void appendError(String text) {
        appendLineImmediate("[error] " + text);
    }

    private void appendLineImmediate(@NotNull String text) {
        outputArea.append(text + "\n");
        outputArea.setCaretPosition(outputArea.getDocument().getLength());
    }

    private void enqueueSystemLine(@NotNull String text) {
        pendingSystemLines.offer(text);
        startTypingIfNeeded();
    }

    private void startTypingIfNeeded() {
        if (typing) {
            return;
        }
        String line = pendingSystemLines.poll();
        if (line == null) {
            return;
        }
        typing = true;
        currentTypingLine = line;
        currentTypingIndex = 0;
        typeTimer.start();
    }

    private void onTypeTick() {
        if (!typing) {
            typeTimer.stop();
            return;
        }

        if (currentTypingIndex < currentTypingLine.length()) {
            char ch = currentTypingLine.charAt(currentTypingIndex++);
            typeTickPlayer.accept(ch);
            outputArea.append(String.valueOf(ch));
            outputArea.setCaretPosition(outputArea.getDocument().getLength());
            return;
        }

        outputArea.append("\n");
        outputArea.setCaretPosition(outputArea.getDocument().getLength());
        typing = false;
        if (pendingSystemLines.isEmpty()) {
            typeTimer.stop();
        } else {
            startTypingIfNeeded();
        }
    }

    private void clearOutputLog() {
        outputArea.setText("");
        pendingSystemLines.clear();
        typing = false;
        currentTypingLine = "";
        currentTypingIndex = 0;
        typeTimer.stop();
    }

    private void cancelPendingAction() {
        pendingAction = PendingAction.NONE;
        eatNewDraft = null;
        bagChoices = List.of();

        appendSystem("入力操作を中断しました。");
    }

    private void finishCurrentTypingLineImmediately() {
        if (!typing) return;

        typeTimer.stop();

        if (currentTypingIndex < currentTypingLine.length()) outputArea.append(currentTypingLine.substring(currentTypingIndex));
        outputArea.append("\n");
        outputArea.setCaretPosition(outputArea.getDocument().getLength());

        typing = false;
        currentTypingLine = "";
        currentTypingIndex = 0;
    }

    private static class MessageFramePanel extends JPanel {
        private final Image frameImage;

        private MessageFramePanel() {
            this.frameImage = AssetImageLoader.load(MESSAGE_FRAME);
            setOpaque(true);
            setBackground(new Color(245, 245, 245, 255));
        }

        @Override
        protected void paintComponent(@NotNull Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);

            if (frameImage != null) {
                g2.drawImage(frameImage, 0, 0, getWidth(), getHeight(), this);
            }

            g2.dispose();
        }

        @Contract(value = " -> new", pure = true)
        @Override
        public @NotNull Dimension getPreferredSize() {
            return new Dimension(760, 500);
        }
    }

    @Override
    public void dispose() {
        typeTimer.stop();
        pendingSystemLines.clear();
        typing = false;
        currentTypingLine = "";
        currentTypingIndex = 0;

        super.dispose();
    }

    private void hideDialog() {
        setVisible(false);
    }

    @Override
    public void setVisible(boolean visible) {
        super.setVisible(visible);

        if (!visible) {
            if (typeTimer != null) typeTimer.stop();
            return;
        }
        if (typeTimer == null) return;
        if (typing) typeTimer.start();
        else startTypingIfNeeded();
        if (inputField != null) inputField.requestFocusInWindow();
    }
}