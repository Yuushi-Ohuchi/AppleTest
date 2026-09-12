package com.raku.fruitGame.fruit.game;

import com.raku.fruitGame.fruit.functionalClass.utility.FruitHistory;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;

/**
 * バッグアイコンから開くインベントリ画面。
 *
 * <p>共有されているFruitHistoryからアイテム一覧を作り、3x5単位でページ表示します。
 */
public class InventoryDialog extends JDialog {
    private static final String INVENTORY_BG = "assets/fruitGame/textures/misc/inventory.png";
    private static final String RIGHT_ARROW = "assets/fruitGame/textures/misc/right_arrow.png";
    private final @NotNull FruitHistory fruitHistory;
    private final @NotNull InventoryPanel inventoryPanel;
    private final @NotNull JButton nextButton;
    private final @NotNull JButton prevButton;
    private final Consumer<FruitState> confirmCallback;
    private final List<FruitState> items = new ArrayList<>();
    private int page;
    private int selectedIndex = -1;

    public InventoryDialog(
            JFrame owner,
            @Nullable Consumer<FruitState> confirmCallback,
            @NotNull FruitHistory fruitHistory
    ) {
        super(owner, "Inventory", false);

        this.confirmCallback = confirmCallback;
        this.fruitHistory = Objects.requireNonNull(
                fruitHistory,
                "fruitHistory must not be null"
        );

        setDefaultCloseOperation(JDialog.DO_NOTHING_ON_CLOSE);
        setSize(1000, 760);
        setLocationRelativeTo(owner);

        this.inventoryPanel = new InventoryPanel();

        this.prevButton = createArrowButton(false);
        this.prevButton.addActionListener(ignored -> {
            if (page > 0) {
                page--;
                inventoryPanel.resetInteractionState();
                SoundPlayer.playUi("page.wav");
                refreshControls();
            }
        });

        this.nextButton = createArrowButton(true);
        this.nextButton.addActionListener(ignored -> {
            if (page < maxPage()) {
                page++;
                inventoryPanel.resetInteractionState();
                SoundPlayer.playUi("page.wav");
                refreshControls();
            }
        });

        JPanel arrowPanel = new JPanel();
        arrowPanel.setOpaque(false);
        arrowPanel.add(prevButton);
        arrowPanel.add(nextButton);

        setLayout(new BorderLayout());
        add(inventoryPanel, BorderLayout.CENTER);
        add(arrowPanel, BorderLayout.SOUTH);

        getRootPane()
                .getInputMap(JPanel.WHEN_IN_FOCUSED_WINDOW)
                .put(
                        KeyStroke.getKeyStroke("ESCAPE"),
                        "close-inventory"
                );

        getRootPane().getActionMap().put("close-inventory", new AbstractAction() {
                    @Override
                    public void actionPerformed(ActionEvent event) {
                        confirmAndClose();
                    }
                }
                );

        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent event) {
                confirmAndClose();
            }
        });
    }

    public void open() {
        loadItemsFromHistory();
        page = 0;
        inventoryPanel.resetInteractionState();
        refreshControls();
        SoundPlayer.playUi("open.wav");
        setVisible(true);
    }

    private void loadItemsFromHistory() {
        items.clear();
        items.addAll(FruitStateFactory.createInventoryStates(fruitHistory));
    }

    private int maxPage() {
        if (items.isEmpty()) {
            return 0;
        }
        return (items.size() - 1) / 15;
    }

    private void refreshControls() {
        prevButton.setEnabled(page > 0);
        nextButton.setEnabled(page < maxPage());
    }

    private void confirmSelection() {
        if (confirmCallback == null || selectedIndex < 0 || selectedIndex >= items.size()) {
            return;
        }
        confirmCallback.accept(items.get(selectedIndex));
    }

    private void confirmAndClose() {
        confirmSelection();
        inventoryPanel.resetInteractionState();
        SoundPlayer.playUi("close.wav");
        setVisible(false);
    }

    private @NotNull JButton createArrowButton(boolean right) {
        JButton button = new JButton();
        button.setPreferredSize(new Dimension(48, 48));
        button.setOpaque(false);
        button.setContentAreaFilled(false);
        button.setBorderPainted(false);
        button.setFocusPainted(false);

        Image base = AssetImageLoader.load(RIGHT_ARROW);
        if (base != null) {
            Image iconImage = right ? base : flipHorizontally(base);
            button.setIcon(new ImageIcon(iconImage.getScaledInstance(40, 40, Image.SCALE_SMOOTH)));
        } else {
            button.setText(right ? ">" : "<");
        }
        return button;
    }

    private static @NotNull Image flipHorizontally(@NotNull Image image) {
        int w = image.getWidth(null);
        int h = image.getHeight(null);
        if (w <= 0 || h <= 0) {
            return image;
        }
        BufferedImage src = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = src.createGraphics();
        g2.drawImage(image, 0, 0, null);
        g2.dispose();

        BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D og = out.createGraphics();
        og.drawImage(src, w, 0, -w, h, null);
        og.dispose();
        return out;
    }

    private final class InventoryPanel extends JPanel {
        private final Image inventoryImage;

        private int hoverIndex = -1;
        private long hoverStartedAt;
        private int mouseX;
        private int mouseY;
        private final Timer tooltipTimer;

        private InventoryPanel() {
            this.inventoryImage = AssetImageLoader.load(INVENTORY_BG);
            this.tooltipTimer = new Timer(1000, ignored -> repaint());
            this.tooltipTimer.setRepeats(false);

            setOpaque(true);
            setBackground(new Color(20, 20, 20));
            setFocusable(true);

            MouseAdapter mouse = new MouseAdapter() {
                @Override
                public void mouseMoved(@NotNull MouseEvent event) {
                    updateHover(event.getX(), event.getY());
                }

                @Override
                public void mouseClicked(@NotNull MouseEvent event) {
                    selectItem(event.getX(), event.getY());
                }

                @Override
                public void mouseExited(MouseEvent event) {
                    tooltipTimer.stop();
                    hoverIndex = -1;
                    repaint();
                }
            };

            addMouseMotionListener(mouse);
            addMouseListener(mouse);
        }

        @Override
        protected void paintComponent(@NotNull Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            int panelW = getWidth();
            int panelH = getHeight();
            int invW = Math.max(500, panelW * 3 / 4);
            int invH = Math.max(500, panelH * 3 / 4);
            int invX = (panelW - invW) / 2;
            int invY = (panelH - invH) / 2;

            if (inventoryImage != null) {
                g2.drawImage(inventoryImage, invX, invY, invW, invH, this);
            } else {
                g2.setColor(new Color(55, 55, 55));
                g2.fill(new RoundRectangle2D.Double(invX, invY, invW, invH, 16, 16));
            }

            int cols = 5;
            int rows = 3;
            int cellW = invW / cols;
            int cellH = invH / rows;

            int start = page * 15;
            int end = Math.min(start + 15, items.size());
            for (int i = start; i < end; i++) {
                int local = i - start;
                int col = local % cols;
                int row = local / cols;

                int cx = invX + col * cellW;
                int cy = invY + row * cellH;

                drawItemCell(g2, cx, cy, cellW, cellH, items.get(i), i == selectedIndex);
            }
            drawPageLabel(g2, panelW, invY + invH + 24);
            drawHoverTooltip(g2);

            g2.dispose();
        }

        private void drawItemCell(@NotNull Graphics2D g2, int x, int y, int w, int h, @NotNull FruitState item, boolean selected) {
            g2.setColor(selected ? new Color(255, 215, 0, 40) : new Color(0, 0, 0, 20));
            g2.fillRoundRect(x + 3, y + 3, w - 6, h - 6, 10, 10);
            g2.setColor(selected ? new Color(255, 215, 0) : new Color(0, 0, 0, 20));
            g2.drawRoundRect(x + 3, y + 3, w - 6, h - 6, 10, 10);

            int iconW = Math.max(110, w - 22);
            int iconH = Math.max(110, h - 46);
            int iconX = x + (w - iconW) / 2;
            int iconY = y + 6;

            if (item.icon() != null) {
                g2.drawImage(item.icon(), iconX, iconY, iconW, iconH, this);
            }

            g2.setColor(new Color(30, 30, 30));
            g2.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 14));
            String qty = "x" + item.quantity();
            g2.drawString(qty, x + w - 42, y + h - 12);
        }

        private void drawPageLabel(@NotNull Graphics2D g2, int panelW, int y) {
            g2.setColor(new Color(230, 230, 230));
            g2.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 13));
            String text = "Page " + (page + 1) + " / " + (maxPage() + 1);
            int textW = g2.getFontMetrics().stringWidth(text);
            g2.drawString(text, (panelW - textW) / 2, y);
        }

        private int findItemIndexAt(int mouseX, int mouseY) {
            int panelWidth = getWidth();
            int panelHeight = getHeight();
            int inventoryWidth = Math.max(500, panelWidth * 3 / 4);
            int inventoryHeight = Math.max(500, panelHeight * 3 / 4);
            int inventoryX = (panelWidth - inventoryWidth) / 2;
            int inventoryY = (panelHeight - inventoryHeight) / 2;
            if (mouseX < inventoryX || mouseX >= inventoryX + inventoryWidth || mouseY < inventoryY || mouseY >= inventoryY + inventoryHeight) return -1;

            int columns = 5;
            int rows = 3;
            int cellWidth = inventoryWidth / columns;
            int cellHeight = inventoryHeight / rows;
            int column = (mouseX - inventoryX) / cellWidth;
            int row = (mouseY - inventoryY) / cellHeight;
            if (column < 0 || column >= columns || row < 0 || row >= rows) return -1;


            int localIndex = row * columns + column;
            int globalIndex = page * 15 + localIndex;
            if (globalIndex < 0 || globalIndex >= items.size()) return -1;

            return globalIndex;
        }

        private void updateHover(int mouseX, int mouseY) {
            this.mouseX = mouseX;
            this.mouseY = mouseY;
            int index = findItemIndexAt(mouseX, mouseY);

            if (index != hoverIndex) {
                hoverIndex = index;
                hoverStartedAt = System.currentTimeMillis();
                tooltipTimer.stop();
                if (hoverIndex >= 0) tooltipTimer.restart();
            }
            repaint();
        }

        private void selectItem(int mouseX, int mouseY) {
            selectedIndex = findItemIndexAt(mouseX, mouseY);
            if (selectedIndex >= 0) SoundPlayer.playUi("select.wav");

            repaint();
        }

        private void resetInteractionState() {
            tooltipTimer.stop();
            hoverIndex = -1;
            selectedIndex = -1;
            repaint();
        }

        private void drawHoverTooltip(@NotNull Graphics2D g2) {
            if (hoverIndex < 0 || hoverIndex >= items.size()) {
                return;
            }
            long elapsed = System.currentTimeMillis() - hoverStartedAt;
            if (elapsed < 1000L) {
                return;
            }

            FruitState item = items.get(hoverIndex);
            String line1 = item.name();
            String line2 = "個数: " + item.quantity();
            String line3 = item.description();
            g2.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 11));

            int w = Math.max(g2.getFontMetrics().stringWidth(line1), Math.max(g2.getFontMetrics().stringWidth(line2), g2.getFontMetrics().stringWidth(line3))) + 16;
            int h = 52;
            int x = Math.max(8, Math.min(mouseX, getWidth() - w - 8));
            int y = Math.max(8, Math.min(mouseY, getHeight() - h - 8));

            g2.setColor(new Color(0, 0, 0, 210));
            g2.fillRoundRect(x, y, w, h, 10, 10);
            g2.setColor(new Color(255, 255, 255));
            g2.drawString(line1, x + 8, y + 14);
            g2.drawString(line2, x + 8, y + 28);
            g2.drawString(line3, x + 8, y + 42);
        }
    }
}