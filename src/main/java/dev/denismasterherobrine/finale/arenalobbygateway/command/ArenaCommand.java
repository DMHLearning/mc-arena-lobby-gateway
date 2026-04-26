package dev.denismasterherobrine.finale.arenalobbygateway.command;

import dev.denismasterherobrine.finale.arenalobbygateway.gui.ArenaPresetGui;
import dev.denismasterherobrine.finale.arenalobbygateway.queue.QueueAdmissionGate;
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
    private final QueueAdmissionGate gate;

    public ArenaCommand(ArenaPresetGui gui, QueueAdmissionGate gate) {
        this.gui = gui;
        this.gate = gate;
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

        if (gate != null && !gate.isOpen()) {
            player.sendMessage("§6[Арена] §cНовые сессии временно приостановлены оператором. Попробуйте позже.");
            return true;
        }

        gui.open(player);
        return true;
    }
}
