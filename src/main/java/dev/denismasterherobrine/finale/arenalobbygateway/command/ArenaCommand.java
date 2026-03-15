package dev.denismasterherobrine.finale.arenalobbygateway.command;

import dev.denismasterherobrine.finale.arenalobbygateway.gui.ArenaPresetGui;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/**
 * Handles the {@code /arena} command.
 * Only players can use it; opens the Arena Preset selection GUI.
 */
public class ArenaCommand implements CommandExecutor {

    private final ArenaPresetGui gui;

    public ArenaCommand(ArenaPresetGui gui) {
        this.gui = gui;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("§cЭта команда доступна только игрокам.");
            return true;
        }

        if (!player.hasPermission("arena.join")) {
            player.sendMessage("§cУ вас нет прав для использования этой команды.");
            return true;
        }

        gui.open(player);
        return true;
    }
}
