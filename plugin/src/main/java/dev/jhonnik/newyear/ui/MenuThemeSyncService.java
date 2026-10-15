package dev.jhonnik.newyear.ui;

import dev.jhonnik.newyear.player.NewYearPlayer;
import dev.jhonnik.newyear.ui.config.MenuThemeConfig;
import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.message.MessageService;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.LinkedHashMap;

public final class MenuThemeSyncService {

    private final ConfigSupplier<MenuThemeConfig> config;
    private final MessageService messageService;

    public MenuThemeSyncService(ConfigSupplier<MenuThemeConfig> config, MessageService messageService) {
        this.config = config;
        this.messageService = messageService;
    }

    public void send(Player player) {
        if (player == null || !player.isOnline()) {
            return;
        }

        NewYearPlayer simulatorPlayer = player.getBungeePlayer();

        if (simulatorPlayer == null || !simulatorPlayer.isModsLoaded()) {
            return;
        }

        messageService.send(
                player,
                MenuThemePayload.CHANNEL,
                new MenuThemePayload(new LinkedHashMap<>(config.get().getColors()))
        );
    }

    public void sendToAll() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            send(player);
        }
    }
}