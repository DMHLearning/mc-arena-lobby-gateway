package dev.denismasterherobrine.finale.arenalobbygateway.gui;

import dev.denismasterherobrine.finale.arenalobbygateway.config.ArenaPreset;
import dev.denismasterherobrine.finale.arenalobbygateway.config.ConfigManager;
import dev.denismasterherobrine.finale.arenalobbygateway.messaging.LobbyOutboundMessenger;
import dev.denismasterherobrine.finale.arenalobbygateway.queue.PlayerQueueState;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.meta.ItemMeta;

/**
 * Handles clicks inside the Arena Preset GUI.
 * Sends JOIN_QUEUE or LEAVE_QUEUE to the matchmaker based on the player's current state.
 */
public class GuiListener implements Listener {

    private final ConfigManager configManager;
    private final PlayerQueueState queueState;
    private final LobbyOutboundMessenger messenger;
    private final ArenaPresetGui gui;

    public GuiListener(ConfigManager configManager, PlayerQueueState queueState,
                       LobbyOutboundMessenger messenger, ArenaPresetGui gui) {
        this.configManager = configManager;
        this.queueState = queueState;
        this.messenger = messenger;
        this.gui = gui;
    }

    private static volatile boolean CHAOS_THROW_ON_CLICK = false;

    /** Chaos hook: when true, every click in the arena GUI raises NullPointerException. */
    public static void setChaosThrowOnClick(boolean value) {
        CHAOS_THROW_ON_CLICK = value;
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;

        String title = PlainTextComponentSerializer.plainText()
                .serialize(event.getView().title());
        if (!ArenaPresetGui.TITLE.equals(title)) return;

        event.setCancelled(true);

        if (CHAOS_THROW_ON_CLICK) {
            throw new NullPointerException("chaos: GUI listener fault");
        }

        if (event.getCurrentItem() == null) return;
        ItemMeta meta = event.getCurrentItem().getItemMeta();
        if (meta == null || !meta.hasDisplayName()) return;

        String clickedName = PlainTextComponentSerializer.plainText()
                .serialize(meta.displayName());

        // Find the preset whose display name matches the clicked item
        ArenaPreset matched = configManager.getPresets().stream()
                .filter(p -> p.displayName().equals(clickedName))
                .findFirst()
                .orElse(null);
        if (matched == null) return;

        player.closeInventory();

        boolean alreadyQueued = queueState.isQueued(player.getUniqueId());
        boolean sameMode = alreadyQueued
                && queueState.getMode(player.getUniqueId())
                             .map(m -> m.equals(matched.mode()))
                             .orElse(false);

        if (sameMode) {
            messenger.sendLeaveQueue(player);
            queueState.dequeue(player.getUniqueId());
            player.sendMessage("§6[Арена] §7Вы вышли из очереди.");
            return;
        }

        if (alreadyQueued) {
            messenger.sendLeaveQueue(player);
            queueState.dequeue(player.getUniqueId());
        }

        if (messenger.sendJoinQueue(player, matched.mode())) {
            queueState.enqueue(player.getUniqueId(), matched.mode());
            player.sendMessage("§6[Арена] §aВы встали в очередь: §f" + matched.displayName());
        } else {
            player.sendMessage("§6[Арена] §cНовые сессии временно приостановлены. Попробуйте позже.");
        }
    }
}
