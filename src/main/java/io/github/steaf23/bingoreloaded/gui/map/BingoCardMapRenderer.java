package io.github.steaf23.bingoreloaded.gui.map;

import io.github.steaf23.bingoreloaded.cards.TaskCard;
import io.github.steaf23.bingoreloaded.player.team.BingoTeam;
import io.github.steaf23.bingoreloaded.slatt.SlattScoring;
import io.github.steaf23.bingoreloaded.tasks.GameTask;
import io.github.steaf23.bingoreloaded.tasks.data.AdvancementTask;
import io.github.steaf23.bingoreloaded.tasks.data.ItemTask;
import io.github.steaf23.bingoreloaded.tasks.data.StatisticTask;
import io.github.steaf23.playerdisplay.inventory.item.ItemTemplate;
import io.github.steaf23.playerdisplay.util.ConsoleMessenger;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javax.imageio.ImageIO;
import org.apache.commons.compress.archivers.sevenz.SevenZArchiveEntry;
import org.apache.commons.compress.archivers.sevenz.SevenZFile;
import org.apache.commons.compress.utils.SeekableInMemoryByteChannel;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.entity.Player;
import org.bukkit.map.MapCanvas;
import org.bukkit.map.MapPalette;
import org.bukkit.map.MapRenderer;
import org.bukkit.map.MapView;
import org.bukkit.map.MinecraftFont;
import org.bukkit.plugin.java.JavaPlugin;
import org.jetbrains.annotations.NotNull;

public class BingoCardMapRenderer extends MapRenderer {
    BingoTeam team;
    private final TaskCard card;
    private final JavaPlugin plugin;
    private SlattScoring scoring;
    private static final Map<NamespacedKey, BufferedImage> allItemImages = new HashMap<>();
    private static final Set<NamespacedKey> flatItems = new HashSet<>();
    private static BufferedImage COMPLETED_OVERLAY = null;
    private static BufferedImage BACKGROUND = null;
    private static BufferedImage ADVANCEMENT_ICON = null;
    private static BufferedImage STATISTIC_ICON = null;

    public void setSlattContext(SlattScoring scoring) {
        this.scoring = scoring;
    }

    public BingoCardMapRenderer(JavaPlugin plugin, TaskCard card, BingoTeam team) {
        this.plugin = plugin;
        this.card = card;
        this.team = team;
        if (allItemImages.isEmpty()) {
            InputStream stream = plugin.getResource("taskimages.7z");

            try (SevenZFile zipped = new SevenZFile(new SeekableInMemoryByteChannel(stream.readAllBytes()))) {
                SevenZArchiveEntry file = zipped.getNextEntry();

                while (file != null) {
                    if (!file.getName().startsWith("items/") && !file.getName().startsWith("blocks/")) {
                        file = zipped.getNextEntry();
                    } else {
                        byte[] content = new byte[(int)file.getSize()];
                        zipped.read(content, 0, content.length);
                        BufferedImage image = ImageIO.read(new ByteArrayInputStream(content));
                        String itemName = file.getName().split("/")[1];
                        NamespacedKey namespace = NamespacedKey.minecraft(itemName.substring(0, itemName.length() - 4));
                        allItemImages.put(namespace, image);
                        if (file.getName().startsWith("items")) {
                            flatItems.add(namespace);
                        }

                        file = zipped.getNextEntry();
                    }
                }

                InputStream overlayStream = plugin.getResource("task_completed.png");
                if (overlayStream != null) {
                    COMPLETED_OVERLAY = ImageIO.read(overlayStream);
                }

                InputStream backgroundStream = plugin.getResource("maptextures/card_background.png");
                if (backgroundStream != null) {
                    BACKGROUND = ImageIO.read(backgroundStream);
                }

                InputStream iconStream = plugin.getResource("maptextures/advancement_icon.png");
                if (iconStream != null) {
                    ADVANCEMENT_ICON = ImageIO.read(iconStream);
                }

                iconStream = plugin.getResource("maptextures/statistic_icon.png");
                if (iconStream != null) {
                    STATISTIC_ICON = ImageIO.read(iconStream);
                }
            } catch (IOException var13) {
                ConsoleMessenger.error(var13.getMessage());
            }

            for (Material mat : Registry.MATERIAL.stream().toList()) {
                if (mat.isItem() && !mat.isAir() && !allItemImages.containsKey(mat.getKey())) {
                    ConsoleMessenger.warn("No task image found for item " + mat.name());
                }
            }

            ConsoleMessenger.log("Added all texture files: " + allItemImages.size());
        }
    }

    @Override
    public void render(@NotNull MapView mapView, @NotNull MapCanvas mapCanvas, @NotNull Player player) {
        int cardSize = this.card.size.size;
        List<GameTask> tasks = this.card.getTasks();
        int offsetFromTopLeft = (5 - cardSize) / 2;
        if (BACKGROUND != null) {
            mapCanvas.drawImage(0, 0, BACKGROUND);
        }

        for (int y = 0; y < cardSize; y++) {
            for (int x = 0; x < cardSize; x++) {
                GameTask task = tasks.get(y * cardSize + x);
                this.drawTaskOnGrid(mapCanvas, task, x + offsetFromTopLeft, y + offsetFromTopLeft);
            }
        }
    }

    public void drawTaskOnGrid(MapCanvas canvas, GameTask task, int gridX, int gridY) {
        ItemTemplate stack = task.toItem();
        Material mat = stack.getMaterial();
        if (this.scoring != null && task.type == GameTask.TaskType.ITEM && task.isCompleted()) {
            Material itemMaterial = ((ItemTask)task.data).material();
            if (!this.scoring.isHolding(this.team, itemMaterial)) {
                mat = itemMaterial;
            }
        }

        NamespacedKey key = mat.getKey();
        int extraOffset = 1;
        if (allItemImages.containsKey(key)) {
            if (flatItems.contains(key)) {
                extraOffset = 4;
            }

            if (task.isCompleted() && COMPLETED_OVERLAY != null) {
            }

            this.drawImageAlphaScissor(canvas, gridX * 24 + 4 + extraOffset, gridY * 24 + 4 + extraOffset, allItemImages.get(mat.getKey()));
            int amount = stack.getAmount();
            if (amount > 1) {
                this.drawTaskAmount(canvas, gridX, gridY, amount);
            }

            if (task.data instanceof AdvancementTask) {
                this.drawImageAlphaScissor(canvas, gridX * 24 + 2, gridY * 24 + 15, ADVANCEMENT_ICON);
            } else if (task.data instanceof StatisticTask) {
                this.drawImageAlphaScissor(canvas, gridX * 24 + 2, gridY * 24 + 15, STATISTIC_ICON);
            }
        }
    }

    private void drawTaskAmount(MapCanvas canvas, int gridX, int gridY, int amount) {
        String amountString = amount + "";
        int xStartOffset = 0;
        if (amountString.length() == 1) {
            xStartOffset = 6;
        }

        canvas.drawText(gridX * 24 + 17 + xStartOffset, gridY * 24 + 21, MinecraftFont.Font, "§47;" + amount);
        canvas.drawText(gridX * 24 + 16 + xStartOffset, gridY * 24 + 20, MinecraftFont.Font, "§58;" + amount);
    }

    private void drawImageAlphaScissor(MapCanvas canvas, int x, int y, BufferedImage image) {
        byte[] bytes = MapPalette.imageToBytes(image);

        for (int x2 = 0; x2 < image.getWidth(null); x2++) {
            for (int y2 = 0; y2 < image.getHeight(null); y2++) {
                int alpha = image.getRGB(x2, y2) >> 24 & 0xFF;
                if (alpha != 0) {
                    canvas.setPixel(x + x2, y + y2, bytes[y2 * image.getWidth() + x2]);
                }
            }
        }
    }
}
