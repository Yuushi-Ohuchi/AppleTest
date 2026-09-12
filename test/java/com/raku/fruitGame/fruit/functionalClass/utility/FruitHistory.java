package com.raku.fruitGame.fruit.functionalClass.utility;

import com.raku.fruitGame.fruit.functionalClass.FruitRecord;
import com.raku.fruitGame.fruit.game.FruitStage;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.*;

/**
 * 果物生成履歴を管理するクラス。
 *
 * <p>内部表現はMap<果物名, その果物の生成記録リスト>です。</p>
 * <p>LinkedHashMapを使い、果物名の挿入順を維持して表示順を安定させます。</p>
 */
@SuppressWarnings("JavadocBlankLines")
public class FruitHistory {
    /**
     * このFruitHistoryインスタンスが所有する履歴本体です。
     *
     * staticではないため、FruitHistoryを複数生成した場合、
     * それぞれが独立したMapを持ちます。
     *
     * 現在はバッグ内の果物と果樹園の木の状態を同じMapへ保存しています。
     * 将来は、プレイヤー個人の所持品と世界共有の木の状態を
     * 別々のクラスへ分離する予定です。
     */
    private final Map<String, List<FruitRecord>> history = new LinkedHashMap<>();

    private static final String CSV_HEADER = "timestamp,fruitName,color,weight,taste,maturity,elapsedSeconds,treeId";

    /**
     * 指定した果物名の「入れ物」を必ず用意します。
     * すでに存在する場合は何もしません。
     */
    private void ensureFruit(String fruitName) {
        history.computeIfAbsent(fruitName, key -> new ArrayList<>());
    }

    public void recordCreationFromText(String fruitNameText, String colorText, String weightText, String tasteText, String maturityText, String elapsedSecondsText, String treeIdText) {
        String fruitName = requireText(fruitNameText, "果物名");
        String color = requireNonNullText(colorText, "色");
        long weight = parseLong(weightText, "重量");
        String taste = requireNonNullText(tasteText, "味");
        FruitStage maturity = parseMaturity(maturityText);
        long elapsedSeconds = parseLong(elapsedSecondsText, "経過秒数");
        int treeId = parseInt(treeIdText);

        recordCreation(fruitName, color, weight, taste, maturity, elapsedSeconds, treeId);
    }

    @Contract("null, _ -> fail")
    private static @NotNull String requireText(String text, String fieldName) {
        if (text == null) throw new IllegalArgumentException(fieldName + "はnullにできません。");

        String trimmed = text.trim();
        if (trimmed.isEmpty()) throw new IllegalArgumentException(fieldName + "は空にできません。");
        return trimmed;
    }

    @Contract("null, _ -> fail")
    private static @NotNull String requireNonNullText(String text, String fieldName) {
        if (text == null) throw new IllegalArgumentException(fieldName + "はnullにできません。");

        return text.trim();
    }

    private static long parseLong(String text, String fieldName) {
        String normalized = requireText(text, fieldName);

        try {
            return Long.parseLong(normalized);
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException(fieldName + "はlong型の整数で入力してください。値: " + normalized, exception);
        }
    }

    private static int parseInt(String text) {
        String normalized = requireText(text, "木ID");

        try {
            return Integer.parseInt(normalized);
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException("木ID" + "はint型の整数で入力してください。値: " + normalized, exception);
        }
    }

    private static @NotNull FruitStage parseMaturity(String text) {
        String normalized = requireText(text, "成熟度");

        for (FruitStage stage : FruitStage.values()) {
            if (stage.name().equalsIgnoreCase(normalized)) return stage;
            if (stage.toString().equalsIgnoreCase(normalized)) return stage;
        }
        throw new IllegalArgumentException("成熟度が不正です。値: " + text);
    }

    /**
     * 生成履歴を1件追加します。
     */
    public void recordCreation(String fruitName, String color, long weight) {
        recordCreation(fruitName, color, weight, "", FruitStage.RIPE, 0L, -1);
    }

    /**
     * 生成履歴を1件追加します。
     * こちらは果樹園の木の状態を記録するためのオーバーロードです。
     * treeId が負の値の場合はバッグ内の果物として扱います。
     * treeId が正の値の場合は果樹園の木の状態として扱い、同じ treeId の既存レコードは削除されます。
     */
    public void recordCreation(String fruitName, String color, long weight, String taste, FruitStage maturity, long elapsedSeconds, int treeId) {
        String normalizedFruitName = requireText(fruitName, "fruitName");
        validateRecordData(normalizedFruitName, color, weight, taste, maturity, elapsedSeconds, treeId);
        FruitRecord record = new FruitRecord(normalizedFruitName, color, weight, taste, maturity, elapsedSeconds, treeId);

        if (treeId < 0) {
            ensureFruit(normalizedFruitName);
            history.get(normalizedFruitName).add(record);
            return;
        }

        removeTreeRecord(treeId);
        ensureFruit(normalizedFruitName);
        history.get(normalizedFruitName).add(record);
    }

    private static void validateRecordData(String fruitName, String color, long weight, String taste, FruitStage maturity, long elapsedSeconds, int treeId) {
        if (fruitName == null) throw new IllegalArgumentException("fruitNameはnullにできません。");
        if (fruitName.isBlank()) throw new IllegalArgumentException("fruitNameは空文字または空白だけにできません。");
        validateSingleLineText(fruitName, "fruitName");
        if (color == null) throw new IllegalArgumentException("colorはnullにできません。");
        validateSingleLineText(color, "color");
        if (weight <= 0L) throw new IllegalArgumentException("weightは1以上でなければなりません。値: " + weight);
        if (taste == null) throw new IllegalArgumentException("tasteはnullにできません。");
        validateSingleLineText(taste, "taste");
        if (maturity == null) throw new IllegalArgumentException("maturityはnullにできません。");
        if (elapsedSeconds < 0L) throw new IllegalArgumentException("elapsedSecondsは0以上でなければなりません。値: " + elapsedSeconds);
        if (treeId < -1) throw new IllegalArgumentException("treeIdは-1以上でなければなりません。値: " + treeId);
    }

    private static void validateSingleLineText(@NotNull String text, String fieldName) {
        if (text.indexOf('\n') >= 0 || text.indexOf('\r') >= 0) throw new IllegalArgumentException(fieldName + "に改行を含めることはできません。");
    }

    public void clearAll() {
        history.clear();
    }

    public void removeTreeRecord(int treeId) {
        if (treeId < 0) throw new IllegalArgumentException("木のtreeIdは0以上でなければなりません。値: " + treeId);
        for (List<FruitRecord> list : history.values()) {
            list.removeIf(record -> record.treeId() == treeId);
        }
        cleanupEmptyFruits();
    }

    public @Nullable FruitRecord findLatestBagRecord(String fruitName) {
        List<FruitRecord> list = history.get(fruitName);
        if (list == null || list.isEmpty()) return null;

        for (int i = list.size() - 1; i >= 0; i--) {
            FruitRecord record = list.get(i);
            if (record.treeId() < 0) {
                return record;
            }
        }
        return null;
    }

    public boolean replaceLatestBagRecord(String fruitName, FruitRecord replacement) {
        if (replacement == null) throw new IllegalArgumentException("replacementはnullにできません。");
        if (!Objects.equals(fruitName, replacement.fruitName())) throw new IllegalArgumentException("置換対象の果物名とreplacementの果物名が一致しません。" + " 対象: " + fruitName + ", replacement: " + replacement.fruitName());
        if (replacement.treeId() != -1) throw new IllegalArgumentException(                 "バッグ記録のtreeIdは-1でなければなりません。値: "                 + replacement.treeId());
        validateRecordData(replacement.fruitName(), replacement.color(), replacement.weight(), replacement.taste(), replacement.maturity(), replacement.elapsedSeconds(), replacement.treeId());

        List<FruitRecord> list = history.get(fruitName);
        if (list == null || list.isEmpty()) return false;

        for (int i = list.size() - 1; i >= 0; i--) {
            FruitRecord current = list.get(i);

            if (current.treeId() == -1) {
                list.set(i, replacement);
                return true;
            }
        }
        return false;
    }

    /**
     * 最新のバッグ記録を削除します。
     */
    public boolean removeLatestBagRecord(String fruitName) {
        List<FruitRecord> list = history.get(fruitName);
        if (list == null || list.isEmpty()) return false;

        for (int i = list.size() - 1; i >= 0; i--) {
            FruitRecord record = list.get(i);

            if (record.treeId() == -1) {
                list.remove(i);
                cleanupEmptyFruits();
                return true;
            }
        }
        return false;
    }
    /**
     * 木の状態を更新または挿入します。
     */
    public void upsertTreeState(int treeId, String fruitName, String color, long weight, String taste, FruitStage maturity, long elapsedSeconds) {
        if (treeId < 0) throw new IllegalArgumentException("木のtreeId は0以上でなければなりません。値: " + treeId);
        recordCreation(fruitName, color, weight, taste, maturity, elapsedSeconds, treeId);
    }

    /**
     * 指定果物の履歴を読み取り専用で返します。
     */
    public @NotNull List<FruitRecord> getHistoryView(String fruitName) {
        List<FruitRecord> list = history.get(fruitName);
        if (list == null) return List.of();
        return List.copyOf(list);
    }

    /**
     * 全履歴を読み取り専用で返します。
     * Map 本体だけでなく、各 List も読み取り専用化して保護します。
     */
    public @NotNull Map<String, List<FruitRecord>> viewAll() {
        Map<String, List<FruitRecord>> snapshot = new LinkedHashMap<>();
        for (Map.Entry<String, List<FruitRecord>> entry : history.entrySet()) snapshot.put(entry.getKey(), List.copyOf(entry.getValue()));
        return Collections.unmodifiableMap(snapshot);
    }

    /**
     * 履歴総件数を返します。
     * 各果物ごとのリストサイズを合算しています。
     */
    public int size() {
        int count = 0;
        for (List<FruitRecord> list : history.values()) {
            count += list.size();
        }
        return count;
    }

    /**
     * 現在の履歴を CSV として保存します。
     * フォーマット: timestamp,fruitName,color,weight
     */
    public void saveCsv(@NotNull Path path) throws IOException {
        List<String> lines = new ArrayList<>();
        lines.add(CSV_HEADER);

        // すべての行に同じ保存時刻を付与する設計
        String timestamp = LocalDateTime.now().format(DateTimeFormatter.ISO_DATE_TIME);

        for (List<FruitRecord> records : history.values()) {
            for (FruitRecord record : records) {
                String line =
                        csv(timestamp) + ","
                                + csv(record.fruitName()) + ","
                                + csv(record.color()) + ","
                                + record.weight() + ","
                                + csv(record.taste()) + ","
                                + record.maturity() + ","
                                + record.elapsedSeconds() + ","
                                + record.treeId();

                lines.add(line);
            }
        }

        Path absolutePath = path.toAbsolutePath();
        Path parent = absolutePath.getParent();

        if (parent == null) throw new IOException("保存先の親ディレクトリを取得できません。保存先: " + absolutePath);

        Files.createDirectories(parent);

        String fileName = absolutePath.getFileName().toString();
        String temporaryPrefix = fileName.length() >= 3 ? fileName : "csv";

        Path temporaryPath = Files.createTempFile(parent, temporaryPrefix, ".tmp");

        try {
            Files.write(temporaryPath, lines, StandardCharsets.UTF_8);
            try {
                Files.move(temporaryPath, absolutePath, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException exception) {
                Files.move(temporaryPath, absolutePath, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(temporaryPath);
        }
    }

    /**
     * CSVを読み込み、履歴を再構築します。
     *
     * <p>読み込んだ記録は、最初に一時的なFruitHistoryへ
     * 構築します。全行の解析に成功した場合だけ、
     * 現在の履歴を置き換えます。</p>
     *
     * <p>列数、不正な数値、不明な成熟度、
     * 不正な引用符または木IDの重複を検出した場合は
     * IOExceptionを投げ、既存履歴を変更しません。</p>
     *
     * @param path 読み込むCSVファイルのパス
     * @throws IOException CSVの読込みまたは解析に失敗した場合
     * @return ファイルが存在し、正常に読み込まれた場合はtrue、それ以外はfalse
     */
    public boolean loadCsv(@NotNull Path path) throws IOException {
        // 初回起動などでファイルがない場合は何もしません。
        if (!Files.exists(path)) return false;
        List<String> lines = Files.readAllLines(path, StandardCharsets.UTF_8);
        if (lines.isEmpty()) throw new IOException("CSVが空であるため、ヘッダーを読み込めません。");
        String actualHeader = lines.get(0);
        if (!CSV_HEADER.equals(actualHeader)) throw new IOException("CSVのヘッダーが不正です。実際の先頭行: " + actualHeader);

        FruitHistory loadedHistory = new FruitHistory();
        Set<String> loadedFruitNames = new LinkedHashSet<>();
        Set<Integer> loadedTreeIds = new HashSet<>();

        // 0行目はヘッダなので 1行目から処理
        for (int i = 1; i < lines.size(); i++) {
            String line = lines.get(i);
            if (line.isEmpty()) continue;

            List<String> cols = splitCsv(line, i + 1);
            if (cols.size() != 8)
                throw new IOException("CSVの列数が不正です。行番号: " + (i + 1) + ", 期待列数: 8" + ", 実際の列数: " + cols.size() + ", 内容: " + line);

            String timestampText = cols.get(0);
            try {
                LocalDateTime.parse(timestampText, DateTimeFormatter.ISO_DATE_TIME);
            } catch (DateTimeParseException exception) {
                throw new IOException("CSVの保存日時列が不正です。行番号: " + (i + 1) + ", 値: " + timestampText, exception);
            }

            String fruitName = cols.get(1);
            String color = cols.get(2);
            long weight;
            String taste;
            FruitStage maturity;
            long elapsedSeconds;
            int treeId;
            try {
                weight = Long.parseLong(cols.get(3));
                if (weight <= 0L) throw new IOException("CSVの重量は1以上でなければなりません。行番号: " + (i + 1) + ", 値: " + weight);
            } catch (NumberFormatException exception) {
                throw new IOException("CSVの重量列が数値ではありません: " + line, exception);
            }

            taste = cols.get(4);
            String maturityText = cols.get(5);
            try {
                maturity = FruitStage.fromString(maturityText);
            } catch (IllegalArgumentException exception) {
                throw new IOException("CSVの成熟度列が不正です。行番号: " + (i + 1) + ", 値: " + maturityText, exception);
            }

            try {
                elapsedSeconds = Long.parseLong(cols.get(6));
                if (elapsedSeconds < 0L) throw new IOException("CSVの経過秒数は0以上でなければいけません。行番号: " + (i + 1) + ", 値: " + elapsedSeconds);
            } catch (NumberFormatException exception) {
                throw new IOException("CSVの経過秒数列が数値ではありません: " + line, exception);
            }
            try {
                treeId = Integer.parseInt(cols.get(7));
                if (treeId < -1) throw new IOException("CSVの木IDは-1以上でなければいけません。行番号: " + (i + 1) + ", 値:" + treeId);
                if (treeId >= 0 && !loadedTreeIds.add(treeId)) throw new IOException("CSV内で木IDが重複しています。行番号: " + (i + 1) + ", 木ID: " + treeId);
            } catch (NumberFormatException exception) {
                throw new IOException("CSVの木ID列が数値ではありません: " + line, exception);
            }

            try {
                loadedHistory.recordCreation(fruitName, color, weight, taste, maturity, elapsedSeconds, treeId);
            } catch (IllegalArgumentException exception) {
                throw new IOException("CSVの記録内容が不正です。行番号: " + (i + 1) + ", 内容: " + line, exception);
            }
        }

        history.clear();
        history.putAll(loadedHistory.history);
        return true;
    }

    public void resetCsv(@NotNull Path path) throws IOException {
        Files.deleteIfExists(path);
        history.clear();
    }

    /**
     * CSV安全化。
     *
     * <p>CSVのルール上、文字列内の " は "" にエスケープし、
     * 項目全体を "..." で囲みます。</p>
     */
    @Contract(pure = true)
    private static @NotNull String csv(@Nullable String text) {
        if (text == null) return "\"\"";
        String escaped = text.replace("\"", "\"\"");
        return "\"" + escaped + "\"";
    }

    /**
     * 1行のCSVを手動で分解します。
     *
     * <p>単純 split(",") を使わない理由:
     * 引用符内のカンマは区切りではなくデータ本体だからです。</p>
     */
    private static @NotNull List<String> splitCsv(@NotNull String line, int lineNumber) throws IOException {
        List<String> cols = new ArrayList<>();
        StringBuilder current = new StringBuilder();

        boolean quoted = false;
        boolean quoteClosed = false;

        for (int i = 0; i < line.length(); i++) {
            char ch = line.charAt(i);

            if (quoted) {
                if (ch == '"') {
                    if (i + 1 < line.length() && line.charAt(i + 1) == '"') {
                        current.append('"');
                        i++;
                    } else {
                        quoted = false;
                        quoteClosed = true;
                    }
                } else current.append(ch);
                continue;
            }

            if (quoteClosed) {
                if (ch == ',') {
                    cols.add(current.toString());
                    current.setLength(0);
                    quoteClosed = false;
                    continue;
                }
                throw new IOException("CSVの終了引用符の直後に不正な文字があります。" + " 行番号: " + lineNumber + ", 文字: " + ch + ", 内容: " + line);
            }

            if (ch == ',') {
                cols.add(current.toString());
                current.setLength(0);
                continue;
            }

            if (ch == '"') {
                if (!current.isEmpty()) throw new IOException("CSVの引用符が項目の途中にあります。" + " 行番号: " + lineNumber + ", 内容: " + line);
                quoted = true;
                continue;
            }
            current.append(ch);
        }
        if (quoted) throw new IOException("CSVの引用符が閉じられていません。" + " 行番号: " + lineNumber + ", 内容: " + line);

        cols.add(current.toString());
        return cols;
    }

    private void cleanupEmptyFruits() {
        history.entrySet().removeIf(entry -> entry.getValue() == null || entry.getValue().isEmpty());
    }

    public @NotNull List<String> getFruitNamesSnapshot() {
        return List.copyOf(history.keySet());
    }
}