package com.raku.fruitGame.fruit.game;

import com.raku.fruitGame.fruit.functionalClass.utility.FruitHistory;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import javax.swing.*;
import java.awt.*;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@SuppressWarnings("JavadocBlankLines")
public class Background extends JPanel {
    private static final String MAIN_MENU_BG = "assets/fruitGame/textures/main_menu/main_menu.png";
    private static final String ORCHARD_BG = "assets/fruitGame/textures/factory/orchard.png";
    private static final String SHOP_BG = "assets/fruitGame/textures/factory/shop.png";
    private static final String ACTION_BUBBLE = "assets/fruitGame/textures/misc/action_bubble.png";
    private final Map<FruitSpecies, Map<FruitStage, Image>> orchardFruitImages = new EnumMap<>(FruitSpecies.class);
    /**
     * 現在のゲームで使用する果物履歴です。
     *
     * Backgroundが生成した一つのFruitHistoryを、
     * 読込、同期、保存、所持品操作で共通して使用します。
     *
     * staticなFruitHistoryをクラス全体で共有するのではなく、
     * Backgroundが所有することで、状態の持ち主を明確にします。
     */
    private final FruitHistory fruitHistory;
    private static final Path CSV_PATH = Path.of("fruit_history.csv");
    private static final Path FERTILIZER_CSV_PATH = Path.of("fertilizer_history.csv");

    /**
     * 現在のゲーム画面で使用する操作パネルです。
     *
     * BackgroundはControlPanelより先に生成されるため、
     * Backgroundのコンストラクタ内ではまだ受け取れません。
     *
     * FrameがBackgroundとControlPanelの両方を生成した後、
     * setControlPanel(...)を呼び出して同じ個体を接続します。
     *
     * ControlPanelが設定されるまでの短い期間はnullであるため、
     * Nullableとして扱います。
     */
    private @Nullable ControlPanel controlPanel;
    private final Image orchardBackground;
    private final Image shopBackground;
    private final Image actionBubble;
    private final @NotNull Player player;
    private final @NotNull OrchardManager orchardManager;
    private Image currentBackground;
    private final @NotNull DemoTimer demoTimer;
    private @Nullable BlackoutOverlay overlay;
    private long spacePressedAt;
    private boolean spaceConsumed;
    private int touchingTreeIndex = -1;

    /**
     * 黒幕アニメーションの保持フェーズで切り替える予定の画面を表します。
     *
     * 一度の画面遷移で選べる移動先は一つだけなので、
     * gotoOrchardとgotoShopという複数のbooleanではなく、
     * 一つのenum値として管理します。
     *
     * NONEは、現在予約されている画面遷移がないことを表します。
     */
    private enum TransitionDestination {
        NONE,
        ORCHARD,
        SHOP
    }

    /**
     * 現在予約されている画面遷移先です。
     *
     * gotoOrchardとgotoShopのような複数のbooleanを使用すると、
     * 両方が同時にtrueになる矛盾した状態を作れてしまいます。
     *
     * enumを一つだけ保持することで、遷移先を必ず一つに限定します。
     */
    private TransitionDestination transitionDestination = TransitionDestination.NONE;

    public Background() {
        setOpaque(true);
        setBackground(new Color(210, 245, 255));
        setFocusable(true);
        Image mainMenuBackground = AssetImageLoader.load(MAIN_MENU_BG);
        this.orchardBackground = AssetImageLoader.load(ORCHARD_BG);
        this.shopBackground = AssetImageLoader.load(SHOP_BG);
        this.actionBubble = AssetImageLoader.load(ACTION_BUBBLE);
        this.player = new Player();
        this.orchardManager = new OrchardManager();
        this.fruitHistory = new FruitHistory();
        this.currentBackground = mainMenuBackground != null ? mainMenuBackground : orchardBackground;
        this.demoTimer = new DemoTimer(this);
        loadOrchardFruitImages();
        loadInitialHistory();
        bindMovementKeys();
        bindActionKeys();
    }

    public void startTransition() {
        this.overlay = new BlackoutOverlay(600L, 2000L);
        this.overlay.start();
        this.demoTimer.start();
        requestFocusInWindow();
        repaint();
    }

    /**
     * 次回の黒幕保持フェーズで、
     * 果樹園へ画面を切り替えるよう予約します。
     *
     * このメソッドを呼んだ時点では背景を変更しません。
     * 実際の変更は、BlackoutOverlayがHOLDINGへ入ったときに
     * updateTransition()が行います。
     */
    public void gotoOrchard() {transitionDestination = TransitionDestination.ORCHARD;}

    /**
     * 次回の黒幕保持フェーズで、
     * 店へ画面を切り替えるよう予約します。
     */
    public void gotoShopMap() {transitionDestination = TransitionDestination.SHOP;}

    public void stopAnimation() {this.demoTimer.stop();}

    public @NotNull Player getPlayer() {return player;}

    public void resetForNewStart() {
        try {
            fruitHistory.resetCsv(CSV_PATH);
        } catch (IOException exception) {
            System.err.println("新規開始時に果物履歴をリセットできませんでした。対象: " + CSV_PATH.toAbsolutePath());
            exception.printStackTrace();
            return;
        }

        try {
            Files.deleteIfExists(FERTILIZER_CSV_PATH);
        } catch (IOException exception) {
            System.err.println("新規開始時に肥料状態ファイルを削除できませんでした。 対象: " + FERTILIZER_CSV_PATH.toAbsolutePath());
            exception.printStackTrace();
            return;
        }

        orchardManager.clearAllPlants();
        player.resetStatusForNewStart();
        player.clearHeldItem();

        touchingTreeIndex = -1;
        spacePressedAt = 0L;
        spaceConsumed = false;
    }

    public void reloadHistoryAndOrchard() {
        loadInitialHistory();
    }

    @Override
    public void paintComponent(@NotNull Graphics g) {
        super.paintComponent(g);

        Graphics2D g2 = (Graphics2D) g.create();

        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,  RenderingHints.VALUE_ANTIALIAS_ON);

        int width = getWidth();
        int height = getHeight();

        if (currentBackground != null) {
            g2.drawImage(currentBackground, 0, 0, width, height, this);
        } else {
            g2.setColor(getBackground());
            g2.fillRect(0, 0, width, height);
        }

        // orchard表示中は human の歩行アニメーションを描画する。
        if (currentBackground == orchardBackground) {
            drawOrchardFruits(g2);
            player.draw(g2, this);
            drawHungerHud(g2, width);
            drawActionBubbleIfNeeded(g2);
        }

        g2.dispose();
    }

    @Override
    public void paint(@NotNull Graphics g) {
        /*
         * JPanel本体の背景、paintComponent()、
         * 子コンポーネントなどを先に描画します。
         */
        super.paint(g);
        if (overlay == null) return;

        Graphics2D g2 = (Graphics2D) g.create();

        try {
            g2.setRenderingHint(
                    RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON
            );

            /*
             * ゲーム画面と子コンポーネントを描いた後、
             * 最前面へ黒幕を重ねて描画します。
             */
            overlay.paint(g2, getWidth(), getHeight());
        } finally {
            /*
             * create()で作成したGraphics2Dの複製を解放します。
             *
             * try内で例外が起きた場合でも、
             * finallyは実行されます。
             */
            g2.dispose();
        }
    }

    private void bindMovementKeys() {
        InputMap inputMap = getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW);
        ActionMap actionMap = getActionMap();

        bindKey(inputMap, actionMap, "pressed LEFT", "left-pressed", () -> player.setMoveLeft(true));
        bindKey(inputMap, actionMap, "released LEFT", "left-released", () -> player.setMoveLeft(false));
        bindKey(inputMap, actionMap, "pressed RIGHT", "right-pressed", () -> player.setMoveRight(true));
        bindKey(inputMap, actionMap, "released RIGHT", "right-released", () -> player.setMoveRight(false));
        bindKey(inputMap, actionMap, "pressed UP", "up-pressed", () -> player.setMoveUp(true));
        bindKey(inputMap, actionMap, "released UP", "up-released", () -> player.setMoveUp(false));
        bindKey(inputMap, actionMap, "pressed DOWN", "down-pressed", () -> player.setMoveDown(true));
        bindKey(inputMap, actionMap, "released DOWN", "down-released", () -> player.setMoveDown(false));

        bindKey(inputMap, actionMap, "pressed A", "a-pressed", () -> player.setMoveLeft(true));
        bindKey(inputMap, actionMap, "released A", "a-released", () -> player.setMoveLeft(false));
        bindKey(inputMap, actionMap, "pressed D", "d-pressed", () -> player.setMoveRight(true));
        bindKey(inputMap, actionMap, "released D", "d-released", () -> player.setMoveRight(false));
        bindKey(inputMap, actionMap, "pressed W", "w-pressed", () -> player.setMoveUp(true));
        bindKey(inputMap, actionMap, "released W", "w-released", () -> player.setMoveUp(false));
        bindKey(inputMap, actionMap, "pressed S", "s-pressed", () -> player.setMoveDown(true));
        bindKey(inputMap, actionMap, "released S", "s-released", ()  -> player.setMoveDown(false));
    }

    private void bindActionKeys() {
        InputMap inputMap = getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW);
        ActionMap actionMap = getActionMap();

        bindKey(inputMap, actionMap, "pressed T", "t-pressed", this::eatHeldItemWithMessage);
        bindKey(inputMap, actionMap, "pressed SPACE", "space-pressed", this::startSpaceUse);
        bindKey(inputMap, actionMap, "released SPACE", "space-released", this::stopSpaceUse);
        bindKey(inputMap, actionMap, "pressed H", "h-harvest", this::harvestTouchedTree);
        bindKey(inputMap, actionMap, "pressed P", "p-fertilize", this::fertilizeTouchedTree);
    }

    /**
     * Playerが木に触れている場合に、操作可能であることを示す
     * 吹き出し画像をPlayerの上へ描画します。
     *
     * このメソッドは描画専用です。
     * どの木に触れているかの判定はBackground.tick()で行い、
     * 結果をtouchingTreeIndexへ保存してあります。
     */
    private void drawActionBubbleIfNeeded(@NotNull Graphics2D g2) {
        if (touchingTreeIndex < 0) {
            return;
        }

        Rectangle playerBounds = player.getBounds();

        if (actionBubble != null) {
            int bubbleW = Math.max(48, playerBounds.width);
            int bubbleH = Math.max(48, playerBounds.height / 2);
            int bubbleX = playerBounds.x + (playerBounds.width - bubbleW) / 2;
            int bubbleY = Math.max(0, playerBounds.y - bubbleH - 8);
            g2.drawImage(actionBubble, bubbleX, bubbleY, bubbleW, bubbleH, this);
        }
    }

    private void startSpaceUse() {
        if (currentBackground != orchardBackground) return;
        long nowMillis = System.currentTimeMillis();

        if (touchingTreeIndex >= 0) {
            FruitState heldFruit = player.getHeldFruit();

            if (heldFruit != null) {
                String heldFruitName = heldFruit.name();

                if (fruitHistory.findLatestBagRecord(heldFruitName) == null) {
                    System.err.println("手持ちの果物に対応するバッグ記録がありません。果物名: " + heldFruitName);
                    if (controlPanel != null) controlPanel.showMessageLog("バッグ内の果物記録が見つからないため、" + "植えることができませんでした。");
                } else {
                    OrchardManager.InteractionResult planted = orchardManager.tryPlant(touchingTreeIndex, heldFruit);
                    if (planted == OrchardManager.InteractionResult.PLANTED) {
                        boolean removed = fruitHistory.removeLatestBagRecord(heldFruitName);
                        if (!removed) System.err.println("植樹に使った果物をバッグから削除できませんでした。"                                     + " 果物名: " + heldFruitName);
                        else {
                            player.clearHeldItem();
                            OrchardManager.OrchardSlot slot = orchardManager.getSlot(touchingTreeIndex);
                            String plantedSpecies = slot == null || slot.species == null ? "unknown" : slot.species.getBaseName();
                            ActionLogCsv.logEvent("plant", "tree:" + touchingTreeIndex, "planted " + plantedSpecies);

                            syncOrchardToHistory(nowMillis);
                            persistGameStateQuietly(nowMillis);

                            spaceConsumed = true;
                            spacePressedAt = 0L;
                            return;
                        }
                    }
                }
            }
        }
        spacePressedAt = nowMillis;
        spaceConsumed = false;
    }

    private void stopSpaceUse() {
        spacePressedAt = 0L;
        spaceConsumed = false;
    }

    /**
     * SPACEキーの長押し操作を1回分更新します。
     *
     * このメソッドはBackground.tick()から約16ミリ秒ごとに呼ばれます。
     * SPACEキーを押してから1500ミリ秒以上経過していれば、
     * 木の手動成長または手持ちアイテムの使用を行います。
     *
     * @param nowMillis
     *        今回のBackground.tick()で取得した基準時刻です。
     *
     *        このメソッド内でSystem.currentTimeMillis()を再取得せず、
     *        Overlay、Player、果樹園などと同じ時刻を使用します。
     */
    private void updateSpaceUseIfNeeded(long nowMillis) {
        /*
         * spacePressedAtが0の場合、SPACEキーは現在押されていません。
         *
         * spaceConsumedがtrueの場合、現在の長押し操作は既に一度
         * 実行済みなので、キーを離すまで再実行しません。
         *
         * 果樹園以外の画面では、木の成長やアイテム使用を行いません。
         */
        if (spacePressedAt == 0L || spaceConsumed || currentBackground != orchardBackground) return;

        /*
         * SPACEキーを押した時刻と、今回のtickの時刻との差から、
         * 長押し時間を求めます。
         */
        long heldMillis = nowMillis - spacePressedAt;

        /*
         * 1500ミリ秒未満なら、まだ長押し操作を成立させません。
         */
        if (heldMillis < 1500L) return;

        if (touchingTreeIndex >= 0) {
            OrchardManager.InteractionResult grew = orchardManager.tryGrowByHold(touchingTreeIndex);

            if (grew == OrchardManager.InteractionResult.GREW) {
                ActionLogCsv.logEvent("grow", "tree:" + touchingTreeIndex, "manual grow by long SPACE");
                syncOrchardToHistory(nowMillis);
                persistGameStateQuietly(nowMillis);
            }
        } else if (player.hasHeldItem()&& !isFertilizer(player.getHeldItemName())) useHeldItemFromBag();


        /*
         * 一度の長押しで処理が何度も発生しないように、
         * 今回のSPACE操作を消費済みにします。
         *
         * 次にSPACEキーを離したとき、stopSpaceUse()によって
         * falseへ戻されます。
         */
        spaceConsumed = true;
        spacePressedAt = 0L;
    }

    private void useHeldItemFromBag() {
        FruitState heldFruit = player.getHeldFruit();
        if (heldFruit == null) return;

        String itemName = heldFruit.name();
        boolean removed = fruitHistory.removeLatestBagRecord(itemName);
        if (!removed) {
            System.err.println("使用する手持ちアイテムをバッグから削除できませんでした。" + " アイテム名: " + itemName);
            if (controlPanel != null) controlPanel.showMessageLog("バッグ内の記録が見つからないため、" + "手持ちアイテムを使用できませんでした。");
            return;
        }

        player.clearHeldItem();
        persistHistoryQuietly();
        ActionLogCsv.logEvent("use", itemName, "held item consumed by long SPACE press");
        if (controlPanel != null) controlPanel.showMessageLog(itemName + "を使用した。");

    }

    private void loadOrchardFruitImages() {
        for (FruitSpecies species : FruitSpecies.values()) {
            Map<FruitStage, Image> images = new EnumMap<>(FruitStage.class);
            images.put(FruitStage.UNRIPE, AssetImageLoader.load(species.iconPathFor(FruitStage.UNRIPE)));
            images.put(FruitStage.RIPE, AssetImageLoader.load(species.iconPathFor(FruitStage.RIPE)));
            images.put(FruitStage.PERFECT, AssetImageLoader.load(species.iconPathFor(FruitStage.PERFECT)));
            orchardFruitImages.put(species, images);
        }
    }

    private void drawOrchardFruits(@NotNull Graphics2D g2) {
        for (OrchardManager.OrchardSlot slot : orchardManager.getSlots()) {
            if (slot.stage == FruitStage.EMPTY || slot.fruitCount <= 0 || slot.species == null) continue;

            Map<FruitStage, Image> speciesImages = orchardFruitImages.get(slot.species);
            if (speciesImages == null) continue;

            Image fruitImage = speciesImages.get(slot.stage);
            if (fruitImage == null) continue;

            Rectangle treeBounds = slot.bounds;
            int fruitSize = Math.max(20, Math.min(treeBounds.width, treeBounds.height) / 2);
            int fruitX = treeBounds.x + (treeBounds.width - fruitSize) / 2;
            int fruitY = treeBounds.y + Math.max(2, treeBounds.height / 5);
            g2.drawImage(fruitImage, fruitX, fruitY, fruitSize, fruitSize, this);
            if (slot.fruitCount > 1) drawFruitCount(g2, fruitX, fruitY, fruitSize, slot.fruitCount);
        }
    }

    private void drawFruitCount(@NotNull Graphics2D g2, int fruitX, int fruitY, int fruitSize, int fruitCount) {
        String text = "x" + fruitCount;
        g2.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 12));
        FontMetrics metrics = g2.getFontMetrics();

        int textWidth = metrics.stringWidth(text);
        int labelX = fruitX + fruitSize - textWidth - 4;
        int labelY = fruitY + fruitSize - 4;

        g2.setColor(new Color(0, 0, 0, 180));
        g2.fillRoundRect(labelX - 3, labelY - metrics.getAscent(), textWidth + 6, metrics.getHeight(), 6, 6);
        g2.setColor(Color.WHITE);
        g2.drawString(text, labelX, labelY);
    }

    private void harvestTouchedTree() {
        if (currentBackground != orchardBackground || touchingTreeIndex < 0) return;

        if (player.hasHeldItem()) {
            if (controlPanel != null) controlPanel.showMessageLog("すでにアイテムを持っているため、収穫できません。");
            return;
        }

        FruitState harvested = orchardManager.tryHarvest(touchingTreeIndex);
        if (harvested == null) return;

        SoundPlayer.playUi("harvest.wav");
        player.setHeldFruit(harvested);
        fruitHistory.recordCreation(harvested.name(), harvested.color(), harvested.weight(), harvested.taste(), harvested.maturity(), 0L, -1);
        long nowMillis = System.currentTimeMillis();
        syncOrchardToHistory(nowMillis);
        persistGameStateQuietly(nowMillis);
        ActionLogCsv.logEvent("harvest", harvested.name(), "harvested from tree " + touchingTreeIndex);
    }

    private void eatHeldItemWithMessage() {
        if (!player.hasHeldItem()) return;

        FruitState eaten = player.getHeldFruit();
        String name = player.getHeldItemName();
        if (isFertilizer(name)) {
            if (controlPanel != null) controlPanel.showAteLog("肥料は食べられない");
            return;
        }

        if (eaten == null || name == null) {
            System.err.println("手持ちアイテムの状態が不正なため、食事を中止しました。");
            return;
        }

        boolean removed = fruitHistory.removeLatestBagRecord(name);
        if (!removed) {
            System.err.println("食べる果物をバッグから削除できませんでした。果物名: " + name);
            if (controlPanel != null) controlPanel.showAteLog(name + "をバッグから削除できなかったため、食事を中止しました。");
            return;
        }
        int recovered = player.recoverHungerFromFruit(eaten);
        player.clearHeldItem();
        persistHistoryQuietly();
        ActionLogCsv.logEvent("eat", name, "ate by T key");
        if (controlPanel != null) controlPanel.showAteLog(name + " (+" + recovered + " 空腹度)");
    }

    private void drawHungerHud(@NotNull Graphics2D g2, int width) {
        int hunger = player.getHunger();
        int barW = Math.max(180, width / 5);
        int barH = 18;
        int x = width - barW - 20;
        int y = 18;

        g2.setColor(new Color(0, 0, 0, 160));
        g2.fillRoundRect(x - 8, y - 8, barW + 16, barH + 32, 12, 12);

        g2.setColor(new Color(240, 240, 240));
        g2.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 13));
        g2.drawString("空腹度 " + hunger + "/100", x, y + 4);

        g2.setColor(new Color(60, 60, 60));
        g2.fillRoundRect(x, y + 10, barW, barH, 10, 10);

        int fillW = (int) Math.round(barW * (hunger / 100.0));
        Color fill = hunger <= 15 ? new Color(220, 70, 70) : (hunger <= 40 ? new Color(230, 170, 50) : new Color(90, 205, 110));
        g2.setColor(fill);
        g2.fillRoundRect(x, y + 10, Math.max(0, fillW), barH, 10, 10);

        g2.setColor(new Color(25, 25, 25));
        g2.drawRoundRect(x, y + 10, barW, barH, 10, 10);

        if (player.isStarving()) {
            g2.setColor(new Color(255, 210, 210));
            g2.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 12));
            g2.drawString("空腹で移動速度が低下中", x, y + 44);
        }
    }

    private void fertilizeTouchedTree() {
        if (currentBackground != orchardBackground || touchingTreeIndex < 0) return;
        String fertilizerName = player.getHeldItemName();
        if (!isFertilizer(fertilizerName)) return;
        if (fruitHistory.findLatestBagRecord(fertilizerName) == null) {
            System.err.println("手持ちの肥料に対応するバッグ記録がありません。" + " 肥料名: " + fertilizerName);
            if (controlPanel != null) controlPanel.showMessageLog("バッグ内の肥料記録が見つからないため、" + "肥料を使用できませんでした。");
            return;
        }

        if (!orchardManager.tryFertilize(touchingTreeIndex)) return;

        boolean removed = fruitHistory.removeLatestBagRecord(fertilizerName);
        if (!removed) {
            System.err.println("使用した肥料をバッグから削除できませんでした。" + " 肥料名: " + fertilizerName);
            if (controlPanel != null) controlPanel.showMessageLog("肥料の消費処理に失敗しました。");
            return;
        }

        OrchardManager.OrchardSlot slot = orchardManager.getSlot(touchingTreeIndex);
        String targetName = slot == null || slot.species == null ? "果物" : slot.species.getJapaneseName();
        int treeId = touchingTreeIndex;

        player.clearHeldItem();
        persistHistoryQuietly();
        SoundPlayer.playUi("fertilize.wav");
        ActionLogCsv.logEvent("fertilize", "tree:" + touchingTreeIndex, "treeId=" + treeId + ", fruit=" + targetName + ", 120s->unripe x2");
        if (controlPanel != null) controlPanel.showMessageLog(targetName + "の木(ID:" + treeId + ")に肥料を与えた。" + "120秒後に未熟果実が2個実る。");

        long nowMillis = System.currentTimeMillis();
        persistFertilizerQuietly(nowMillis);
    }
    /**
     * ゲーム開始時に、保存されているゲーム状態を読み込みます。
     *
     * 果物履歴と肥料状態は別々のファイルから独立して読み込みます。
     * そのため、一方のファイルが存在しない場合や読込に失敗した場合でも、
     * もう一方の読込処理は実行されます。
     */
    private void loadInitialHistory() {
        long nowMillis = System.currentTimeMillis();

        loadFruitHistoryQuietly();
        loadFertilizerHistoryQuietly(nowMillis);
    }

    /**
     * 果物履歴をCSVから読み込み、
     * 読み込んだ木の状態を果樹園へ復元します。
     *
     * ファイルが存在しない場合は、新規ゲームとみなして何もしません。
     * 読込に失敗した場合はエラーを記録し、ゲーム自体は継続します。
     */
    private void loadFruitHistoryQuietly() {
        if(!Files.exists(CSV_PATH)) return;
        try {
           fruitHistory.loadCsv(CSV_PATH);
           orchardManager.restoreFromHistory(fruitHistory.viewAll());
        } catch (IOException exception) {
            System.err.println("果物履歴の読込に失敗しました。" + " 読込元: " + CSV_PATH.toAbsolutePath());
            exception.printStackTrace();
        }
    }

    /**
     * 肥料を与えてからの経過状態をCSVから読み込み、
     * 対応する木へ復元します。
     *
     *  @param nowMillis
     *        読込時点の基準時刻です。
     *        保存されていた経過秒数から、
     *        肥料を与えた時刻を復元するために使用します。
     */
    private void loadFertilizerHistoryQuietly(long nowMillis) {
        if (!Files.exists(FERTILIZER_CSV_PATH)) return;
        try {
            orchardManager.restoreFertilizerElapsed(FertilizerCsv.load(FERTILIZER_CSV_PATH), nowMillis);
        } catch (IOException exception) {
            System.err.println("肥料の経過状態の読込に失敗しました。" + " 読込元: " + FERTILIZER_CSV_PATH.toAbsolutePath());
            exception.printStackTrace();
        }
    }

    /**
     * 果樹園にあるすべての木の現在状態を、
     * メモリ上のFruitHistoryへ反映します。
     *
     * このメソッドはCSVファイルへの保存を行いません。
     * ファイル保存が必要な場合は、このメソッドを呼んだ後に
     * persistGameStateQuietly(...)を明示的に呼び出します。
     *
     * @param nowMillis
     * 今回のBackground.tick()で取得した基準時刻です。
     *
     * 各木の植樹からの経過秒数を計算するときに使用します。
     * 木ごとにSystem.currentTimeMillis()を呼ばず、
     * すべての木を同じ時刻の状態として記録します。
     */
    private void syncOrchardToHistory(long nowMillis) {
        for (int i = 0; i < orchardManager.getSlots().size(); i++) {
            OrchardManager.OrchardSlot slot = orchardManager.getSlot(i);
            if (slot == null) {
                continue;
            }
            if (slot.stage == FruitStage.EMPTY) {
                fruitHistory.removeTreeRecord(i);
                continue;
            }

            String fruitName = OrchardManager.toFruitName(slot.species, slot.stage);
            FruitStage maturity = switch (slot.stage) {
                case UNRIPE -> FruitStage.UNRIPE;
                case RIPE -> FruitStage.RIPE;
                case PERFECT -> FruitStage.PERFECT;
                case EMPTY ->  FruitStage.EMPTY;
            };
            String taste = switch (slot.stage) {
                case UNRIPE -> "なし";
                case RIPE -> "おいしい";
                case PERFECT -> "最高においしい";
                case EMPTY -> "";
            };

            fruitHistory.upsertTreeState(
                    i,
                    fruitName,
                    slot.stage == FruitStage.UNRIPE ? "緑" : slot.species.getRipeColor(),
                    Math.max(1L, slot.fruitCount),
                    taste,
                    maturity,
                    slot.elapsedSeconds(nowMillis)
            );
        }
    }

    /**
     * 現在のゲーム状態を、対応するCSVファイルへ保存します。
     * このメソッドは次の2種類の状態を保存します。
     *
     * 1. FruitHistory
     *    fruit_history.csvへ、バッグ内の果物と木の状態を保存します。
     *
     * 2. 肥料の経過状態
     *    fertilizer_history.csvへ、肥料を与えてからの経過時間を保存します。
     *
     * 保存中にIOExceptionが発生してもゲームを停止させず、
     * 保存できなかった状態でゲームを継続します。
     *
     * @param nowMillis
     *        今回のゲーム更新で使用している基準時刻です。
     *        肥料を与えてからの経過秒数を計算するために使用します。
     */
    private void persistGameStateQuietly(long nowMillis) {
        persistHistoryQuietly();
        persistFertilizerQuietly(nowMillis);
    }

    /**
     * Quietlyは、失敗を完全に無視するという意味ではありません。
     *
     * IOExceptionを呼び出し元へ投げ直してゲームを停止させる代わりに、
     * このメソッド内でエラー内容を記録し、ゲーム進行を継続します。
     */
    private void persistHistoryQuietly() {
        try {
            fruitHistory.saveCsv(CSV_PATH);
        } catch (IOException exception) {
            System.err.println("FruitHistoryの保存に失敗しました。" + " 保存先: " + CSV_PATH.toAbsolutePath());
            exception.printStackTrace();
        }
    }

    /**
     * 肥料を与えてからの経過状態をCSVへ保存します。
     *
     * @param nowMillis
     *        経過時間の計算に使用する基準時刻です。
     */
    private void persistFertilizerQuietly(long nowMillis) {
        try {
            FertilizerCsv.save(FERTILIZER_CSV_PATH, orchardManager.snapshotFertilizerElapsed(nowMillis));
        } catch (IOException exception) {
            System.err.println("肥料の経過状態の保存に失敗しました。" + " 保存先: " + FERTILIZER_CSV_PATH.toAbsolutePath());
            exception.printStackTrace();
        }
    }

    private static boolean isFertilizer(@Nullable String itemName) {
        return itemName != null && (itemName.contains("肥料") || itemName.toLowerCase().contains("fertilizer"));
    }

    private static void bindKey(@NotNull InputMap inputMap, @NotNull ActionMap actionMap, String keyStroke, String actionName, @NotNull Runnable action) {
        inputMap.put(KeyStroke.getKeyStroke(keyStroke), actionName);
        actionMap.put(actionName, new AbstractAction() {
            @Override
            public void actionPerformed(java.awt.event.ActionEvent event) {
                action.run();
            }
        });
    }

    /**
     * ゲーム状態を1回分更新するための共通入口です。
     *
     * DemoTimerから約16ミリ秒ごとに呼び出されます。
     * このメソッドが終了した後、DemoTimerがrepaint()を呼び出し、
     * 更新後の状態を画面へ描画します。
     *
     * 状態更新をpaintComponent()から分離することで、
     * OSによる再描画回数がゲーム進行へ影響することを防ぎます。
     */
    public void tick() {
        long now = System.currentTimeMillis();

        if (overlay != null) overlay.update(now);
        updateTransition();
        if (overlay != null && overlay.isFinished()) overlay = null;

        int width = getWidth();
        int height = getHeight();
        if (width <= 0 || height <= 0) return;

        /*
         * 果樹園以外の画面では木との衝突判定を使用しません。
         * そのため、Playerが保持する通行不能領域を空にします。
         */
        if (currentBackground != orchardBackground) {
            player.setBlockedAreas(List.of());
            player.synchronizeUpdateTime(now);
            return;
        }
        /*
         * 現在の画面サイズを基準に、36本の木の位置と
         * 当たり判定領域を計算し直します。
         */
        orchardManager.updateLayout(width, height);

        List<Rectangle> orchardBounds = orchardManager.getTreeBounds();

        /*
         * Playerを移動させる前に木の当たり判定領域を渡します。
         * 順序を逆にすると、Playerは前回の古い木の配置を使って
         * 移動判定をする可能性があります。
         */
        player.setBlockedAreas(orchardBounds);

        /*
         * Playerの位置、空腹度、向き、歩行アニメーションを
         * 今回の時刻まで進めます。
         */
        player.tick(width, height, now);

        /*
         * Playerの更新後の座標を使い、
         * 現在触れている木を判定します。
         *
         * 木に触れていない場合は-1になります。
         */
        touchingTreeIndex = orchardManager.findTouchedTree(player.getBounds());

        /*
         * 現実の経過時間を基準に木の成長状態を更新します。
         *
         * どれかの木の状態が変化した場合にだけ、
         * 果樹園の状態を履歴およびCSVへ同期します。
         */
        if (orchardManager.updateGrowth(now)) {
            syncOrchardToHistory(now);
            persistGameStateQuietly(now);
        }

        /*
         * SPACEキーが押されたまま1.5秒以上経過したかを確認し、
         * 必要なら木の手動成長または手持ちアイテムの使用を行います。
         */
        updateSpaceUseIfNeeded(now);
    }

    /**
     * 黒幕がHOLDINGへ入った瞬間に、
     * 予約されている画面へ背景を切り替えます。
     *
     * このメソッドはBackground.tick()から呼ばれます。
     * 描画処理ではなく、現在画面を変更する状態更新処理です。
     */
    private void updateTransition() {
        if (overlay == null) return;
        if (!overlay.consumeEnteredHoldPhase()) return;

        switch (transitionDestination) {
            case ORCHARD -> {
                if (orchardBackground != null) {
                    currentBackground = orchardBackground;
                    if (controlPanel != null) controlPanel.resetAllButton();
                }
            }

            case SHOP -> {
                if (shopBackground != null) {
                    currentBackground = shopBackground;
                    if (controlPanel != null) controlPanel.resetAllButton();
                }
            }

            case NONE -> {}
        }
        transitionDestination = TransitionDestination.NONE;
    }

    /**
     * 現在のゲームが使用しているFruitHistoryを返します。
     *
     * 新しいFruitHistoryを作るのではなく、
     * Backgroundが既に所有している同一インスタンスを返します。
     */
    public @NotNull FruitHistory getFruitHistory() {
        return fruitHistory;
    }

    /**
     * このBackgroundと組み合わせて使用するControlPanelを設定します。
     *
     * Frameは最初にBackgroundを生成し、その後でControlPanelを生成します。
     * 両方の生成が完了した後、このメソッドによって接続します。
     *
     * @param controlPanel
     *        現在のゲーム画面で実際に使用するControlPanelです。
     */
    public void setControlPanel(@NotNull ControlPanel controlPanel) {
        this.controlPanel = Objects.requireNonNull(controlPanel);
    }
}