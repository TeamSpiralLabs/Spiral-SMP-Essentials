package dev.spiralsmp.plugin.utils;

import net.kyori.adventure.key.Key;
import net.kyori.adventure.sound.Sound;
import org.bukkit.entity.Player;

public enum SoundUtil {
    TICK(Key.key("minecraft", "ui.button.click"), Sound.Source.MASTER, 0.5f, 1.2f),
    SUCCESS(Key.key("minecraft", "entity.player.levelup"), Sound.Source.MASTER, 0.5f, 1.0f),
    ERROR(Key.key("minecraft", "entity.villager.no"), Sound.Source.MASTER, 0.5f, 1.0f),
    CANCELLED(Key.key("minecraft", "block.note_block.bass"), Sound.Source.MASTER, 1.0f, 0.5f);

    private final Sound sound;

    SoundUtil(Key soundKey, Sound.Source source, float volume, float pitch) {
        this.sound = Sound.sound(soundKey, source, volume, pitch);
    }

    public void play(Player player) {
        player.playSound(this.sound);
    }
}
