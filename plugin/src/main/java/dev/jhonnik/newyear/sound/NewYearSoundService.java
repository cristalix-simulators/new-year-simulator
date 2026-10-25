package dev.jhonnik.newyear.sound;

import dev.jhonnik.newyear.NewYearChannel;
import dev.jhonnik.newyear.sound.config.NewYearSoundConfig;
import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.message.MessageService;
import dev.matswuuu.message.event.ModLoadedEvent;
import gg.cristalix.wada.Wada;
import gg.cristalix.wada.component.soundplayer.data.Sound;
import gg.cristalix.wada.component.soundplayer.data.SoundCategory;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;

public final class NewYearSoundService implements Listener {

    private final ConfigSupplier<NewYearSoundConfig> config;
    private final MessageService messages;

    public NewYearSoundService(ConfigSupplier<NewYearSoundConfig> config, MessageService messages) {
        this.config = config;
        this.messages = messages;
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onModLoaded(ModLoadedEvent event) {
        sendSettings(event.getPlayer());
    }

    public void sendSettings(Player player) {
        messages.send(player, NewYearChannel.SOUND_SETTINGS, baseUrl());
    }

    public void reload() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            sendSettings(player);
        }
    }

    public void play(Player player, String name, float volume, float pitch) {
        if (player == null || !player.isOnline()) return;
        Wada.get().getSoundPlayer().play(sound(player.getLocation(), name, volume, pitch), player);
    }

    public void playWorld(Location location, String name, float volume, float pitch) {
        Wada.get().getSoundPlayer().playWorld(sound(location, name, volume, pitch));
    }

    private Sound sound(Location location, String name, float volume, float pitch) {
        return Sound.builder()
                .url(baseUrl() + name + ".ogg")
                .location(location)
                .volume(volume)
                .pitch(pitch)
                .category(SoundCategory.MASTER)
                .build();
    }

    private String baseUrl() {
        String url = config.get().getBaseUrl();
        return url.endsWith("/") ? url : url + "/";
    }
}
