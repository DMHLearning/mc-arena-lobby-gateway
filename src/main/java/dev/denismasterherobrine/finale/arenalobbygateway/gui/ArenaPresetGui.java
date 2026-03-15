package dev.denismasterherobrine.finale.arenalobbygateway.gui;

import dev.denismasterherobrine.finale.arenalobbygateway.config.ArenaPreset;
import dev.denismasterherobrine.finale.arenalobbygateway.queue.PlayerQueueState;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;

/**
 * Builds the arena-selection inventory GUI and opens it for a player.
 *
 * Layout (27 slots, 3 rows):
 *   Row 0 + Row 2: gray glass pane border
 *   Row 1 center slots: preset items, left-to-right from slot 10
 */
public class ArenaPresetGui {

    /** Internal title used by GuiListener to identify this GUI. */
    public static final String TITLE = "Выбор Арены";

    private static final Material BORDER_MATERIAL = Material.GRAY_STAINED_GLASS_PANE;

    private final List<ArenaPreset> presets;
    private final PlayerQueueState queueState;

    public ArenaPresetGui(List<ArenaPreset> presets, PlayerQueueState queueState) {
        this.presets = presets;
        this.queueState = queueState;
    }

    /**
     * Creates and opens the GUI for the given player.
     */
    public void open(Player player) {
        Inventory inv = Bukkit.createInventory(null, 27,
                Component.text(TITLE, NamedTextColor.DARK_PURPLE).decoration(TextDecoration.BOLD, true));

        fillBorder(inv);
        placePresets(inv, player);

        player.openInventory(inv);
    }

    private void fillBorder(Inventory inv) {
        ItemStack glass = new ItemStack(BORDER_MATERIAL);
        ItemMeta meta = glass.getItemMeta();
        meta.displayName(Component.text(" "));
        glass.setItemMeta(meta);

        for (int i = 0; i < 9; i++) {
            inv.setItem(i, glass.clone());
            inv.setItem(18 + i, glass.clone());
        }
        inv.setItem(9, glass.clone());
        inv.setItem(17, glass.clone());
    }

    private void placePresets(Inventory inv, Player player) {
        int[] slots = {10, 11, 12, 13, 14, 15, 16};

        boolean playerQueued = queueState.isQueued(player.getUniqueId());
        String queuedMode = queueState.getMode(player.getUniqueId()).orElse(null);

        for (int i = 0; i < presets.size() && i < slots.length; i++) {
            ArenaPreset preset = presets.get(i);
            inv.setItem(slots[i], buildPresetItem(preset, playerQueued, queuedMode));
        }
    }

    private ItemStack buildPresetItem(ArenaPreset preset, boolean playerQueued, String queuedMode) {
        boolean isThisQueued = playerQueued && preset.mode().equals(queuedMode);

        ItemStack item = new ItemStack(preset.icon());
        ItemMeta meta = item.getItemMeta();

        Component name = Component.text(preset.displayName(),
                isThisQueued ? NamedTextColor.YELLOW : NamedTextColor.WHITE)
                .decoration(TextDecoration.BOLD, true)
                .decoration(TextDecoration.ITALIC, false);
        meta.displayName(name);

        // Lore
        List<Component> lore = new ArrayList<>();
        for (String line : preset.lore()) {
            lore.add(LegacyComponentSerializer.legacySection().deserialize(line)
                    .decoration(TextDecoration.ITALIC, false));
        }
        lore.add(Component.text(" ").decoration(TextDecoration.ITALIC, false));

        if (isThisQueued) {
            lore.add(Component.text("✓ Вы в очереди", NamedTextColor.GREEN)
                    .decoration(TextDecoration.ITALIC, false));
            lore.add(Component.text("Нажмите, чтобы выйти из очереди", NamedTextColor.GRAY)
                    .decoration(TextDecoration.ITALIC, false));
        } else if (playerQueued) {
            lore.add(Component.text("Вы уже в очереди на другой режим", NamedTextColor.YELLOW)
                    .decoration(TextDecoration.ITALIC, false));
            lore.add(Component.text("Нажмите, чтобы сменить режим", NamedTextColor.GRAY)
                    .decoration(TextDecoration.ITALIC, false));
        } else {
            lore.add(Component.text("Нажмите, чтобы встать в очередь", NamedTextColor.GRAY)
                    .decoration(TextDecoration.ITALIC, false));
        }

        meta.lore(lore);
        item.setItemMeta(meta);
        return item;
    }
}
