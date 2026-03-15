package dev.denismasterherobrine.finale.arenalobbygateway.messaging;

import com.google.common.io.ByteArrayDataInput;
import com.google.common.io.ByteStreams;
import dev.denismasterherobrine.finale.arenalobbygateway.queue.PlayerQueueState;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.messaging.PluginMessageListener;

import java.util.UUID;
import java.util.logging.Logger;

/**
 * Receives responses from the Velocity arena-matchmaker on the
 * {@code arenamatchmaker:response} channel and notifies the player.
 *
 * Handled message types (inbound, Velocity → Paper):
 *   QUEUE_STATUS (0x10) — queue position update
 *   ASSIGNED     (0x11) — player routed to arena server
 *   WAIT         (0x12) — no arena available yet
 */
public class LobbyInboundListener implements PluginMessageListener {

    private final PlayerQueueState queueState;
    private final Logger logger;

    public LobbyInboundListener(PlayerQueueState queueState, Logger logger) {
        this.queueState = queueState;
        this.logger = logger;
    }

    @Override
    public void onPluginMessageReceived(String channel, Player unused, byte[] message) {
        if (!MatchmakerChannels.CHANNEL_RESPONSE.equals(channel)) return;

        ByteArrayDataInput in = ByteStreams.newDataInput(message);
        try {
            byte typeId = in.readByte();

            if (typeId == MatchmakerChannels.QUEUE_STATUS) {
                handleQueueStatus(in);
            } else if (typeId == MatchmakerChannels.ASSIGNED) {
                handleAssigned(in);
            } else if (typeId == MatchmakerChannels.WAIT) {
                handleWait(in);
            } else {
                logger.warning("[ArenaLobbyGateway] Unknown response type: 0x"
                        + Integer.toHexString(typeId & 0xFF));
            }
        } catch (Exception e) {
            logger.warning("[ArenaLobbyGateway] Failed to parse matchmaker response: " + e.getMessage());
        }
    }

    /**
     * Wire format: byte QUEUE_STATUS | long MSB | long LSB | int position | long etaMs | byte degraded
     */
    private void handleQueueStatus(ByteArrayDataInput in) {
        UUID playerId = readUUID(in);
        int position = in.readInt();
        long etaMs = in.readLong();
        boolean degraded = in.readByte() == 1;

        Player player = Bukkit.getPlayer(playerId);
        if (player == null) return;

        String posText = position > 0 ? "#" + position : "?";
        String etaText = etaMs > 0 ? " (~" + (etaMs / 1000) + "с)" : "";
        String degradedSuffix = degraded ? " §e(пониженное качество)" : "";

        player.sendMessage(Component.text(
                "§6[Арена] §7Ваша позиция в очереди: §f" + posText + etaText + degradedSuffix
        ));
    }

    /**
     * Wire format: byte ASSIGNED | long MSB | long LSB | UTF targetServer
     */
    private void handleAssigned(ByteArrayDataInput in) {
        UUID playerId = readUUID(in);
        String targetServer = in.readUTF();

        queueState.dequeue(playerId);

        Player player = Bukkit.getPlayer(playerId);
        if (player == null) return;

        player.sendMessage(Component.text(
                "Арена найдена! Подключаемся...", NamedTextColor.GREEN
        ));
        logger.info("[ArenaLobbyGateway] Player " + player.getName()
                + " assigned to server: " + targetServer);
    }

    /**
     * Wire format: byte WAIT | long MSB | long LSB | UTF reason
     */
    private void handleWait(ByteArrayDataInput in) {
        UUID playerId = readUUID(in);
        String reason = in.readUTF();

        Player player = Bukkit.getPlayer(playerId);
        if (player == null) return;

        player.sendMessage(Component.text(
                "§6[Арена] §7Свободных арен нет, ожидайте... (" + reason + ")"
        ));
    }

    private static UUID readUUID(ByteArrayDataInput in) {
        return new UUID(in.readLong(), in.readLong());
    }
}
