package dev.denismasterherobrine.finale.arenalobbygateway.config;

import org.bukkit.Material;

import java.util.List;

/**
 * Immutable description of a selectable arena preset shown in the GUI.
 * Loaded from config.yml's {@code presets} list.
 */
public record ArenaPreset(
        String id,
        String displayName,
        String mode,
        Material icon,
        List<String> lore
) {
    /**
     * Convenience factory that resolves the Material from its string name,
     * falling back to BARRIER when the name is invalid.
     */
    public static ArenaPreset of(String id, String displayName, String mode,
                                 String iconName, List<String> lore) {
        Material mat;
        try {
            mat = Material.valueOf(iconName.toUpperCase());
        } catch (IllegalArgumentException e) {
            mat = Material.BARRIER;
        }
        return new ArenaPreset(id, displayName, mode, mat, lore);
    }
}
