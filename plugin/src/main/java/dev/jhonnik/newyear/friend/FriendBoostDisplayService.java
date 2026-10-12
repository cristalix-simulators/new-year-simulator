package dev.jhonnik.newyear.friend;

import dev.jhonnik.newyear.friend.config.FriendBoostConfig;
import gg.cristalix.wada.color.Color;
import gg.cristalix.wada.color.palette.Palette;
import gg.cristalix.wada.component.booster.IBoosterManager;
import gg.cristalix.wada.component.booster.data.Booster;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

public final class FriendBoostDisplayService {

    private final FriendBoostService service;
    private final IBoosterManager boosterManager;

    private final Set<UUID> readyPlayers = new HashSet<>();
    private final Map<UUID, Card> cards = new HashMap<>();

    private FriendBoostConfig config;
    private Color color;

    public FriendBoostDisplayService(FriendBoostService service, IBoosterManager boosterManager, FriendBoostConfig config) {
        this.service = service;
        this.boosterManager = boosterManager;
        this.config = config;
        this.color = requireColor(config);
    }

    public static Color requireColor(FriendBoostConfig config) {
        return Objects.requireNonNull(
                Palette.getByName(config.getDisplay().getColor()),
                "Unknown friend boost color: " + config.getDisplay().getColor()
        );
    }

    public void configure(FriendBoostConfig config) {
        Color newColor = requireColor(config);

        hideAll();

        this.config = config;
        this.color = newColor;
    }

    public void clientReady(Player player) {
        UUID playerId = player.getUniqueId();

        hide(playerId);
        readyPlayers.add(playerId);

        sync(playerId);
    }

    public void remove(UUID playerId) {
        hide(playerId);
        readyPlayers.remove(playerId);
    }

    public void tick() {
        for (UUID playerId : Set.copyOf(readyPlayers)) {
            sync(playerId);
        }
    }

    private void sync(UUID playerId) {
        Player player = Bukkit.getPlayer(playerId);
        if (player == null) {
            remove(playerId);
            return;
        }

        FriendBoostService.View view = service.getView(playerId);

        if (!config.getDisplay().isEnabled() || view.multiplier() <= 1.0) {
            hide(playerId);
            return;
        }

        String title = render(config.getDisplay().getTitle(), view);
        String description = render(config.getDisplay().getDescription(), view);

        Card card = cards.get(playerId);

        if (card == null) {
            Booster booster = Booster.builder()
                    .title(title)
                    .ownerName(config.getDisplay().getOwnerName())
                    .description(description)
                    .texture(config.getDisplay().getTexture())
                    .color(color)
                    .thankingEnabled(false)
                    .build();

            boosterManager.enable(booster, player);

            cards.put(playerId, new Card(booster, title, description));
            return;
        }

        if (!card.title().equals(title)) {
            boosterManager.setTitle(card.booster(), title);
        }

        if (!card.description().equals(description)) {
            boosterManager.setDescription(card.booster(), description);
        }

        cards.put(playerId, new Card(card.booster(), title, description));
    }

    private String render(String template, FriendBoostService.View view) {
        return template
                .replace("{friends}", Integer.toString(view.friendCount()))
                .replace("{countedFriends}", Integer.toString(view.countedFriends()))
                .replace("{maxFriends}", Integer.toString(config.getMaxFriends()))
                .replace("{multiplier}", number(view.multiplier()))
                .replace("{bonusPercent}", number((view.multiplier() - 1.0) * 100.0));
    }

    private static String number(double value) {
        return BigDecimal.valueOf(value)
                .setScale(4, RoundingMode.HALF_UP)
                .stripTrailingZeros()
                .toPlainString();
    }

    private void hide(UUID playerId) {
        Card card = cards.remove(playerId);
        if (card == null) {
            return;
        }

        Player player = Bukkit.getPlayer(playerId);
        if (player != null) {
            boosterManager.disable(card.booster(), player);
        }
    }

    private void hideAll() {
        for (UUID playerId : Set.copyOf(cards.keySet())) {
            hide(playerId);
        }
    }

    public void clear() {
        hideAll();
        readyPlayers.clear();
    }

    private record Card(Booster booster, String title, String description) {
    }
}