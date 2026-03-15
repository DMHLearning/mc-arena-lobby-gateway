package dev.denismasterherobrine.finale.arenalobbygateway.messaging;

import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * Sends outbound Plugin Messaging packets from the lobby to the Velocity proxy
 * (arena-matchmaker) on the {@code arenamatchmaker:join} channel.
 */
public class LobbyOutboundMessenger {

    private final JavaPlugin plugin;

    public LobbyOutboundMessenger(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    /**
     * Enqueues the player for the given arena mode.
     * Requires at least one online player to be present (Paper limitation for PMC sends).
     */
    public void sendJoinQueue(Player player, String mode) {
        byte[] payload = MatchmakerChannels.buildJoinQueue(player.getUniqueId(), mode);
        player.sendPluginMessage(plugin, MatchmakerChannels.CHANNEL_JOIN, payload);
        plugin.getLogger().fine("Sent JOIN_QUEUE for " + player.getName() + " mode=" + mode);
    }

    /**
     * Removes the player from any active queue they are in.
     */
    public void sendLeaveQueue(Player player) {
        byte[] payload = MatchmakerChannels.buildLeaveQueue(player.getUniqueId());
        player.sendPluginMessage(plugin, MatchmakerChannels.CHANNEL_JOIN, payload);
        plugin.getLogger().fine("Sent LEAVE_QUEUE for " + player.getName());
    }
}
