package dev.jhonnik.newyear.abuse;

import dev.jhonnik.newyear.abuse.config.AbuseConfig;
import dev.jhonnik.newyear.abuse.config.AbuseProperties;
import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.matswuuu.simulator.notification.Notification;
import dev.matswuuu.simulator.notification.NotificationService;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import gg.cristalix.wada.Wada;
import gg.cristalix.wada.color.palette.Palette;
import gg.cristalix.wada.component.booster.IBoosterManager;
import gg.cristalix.wada.component.booster.data.Booster;
import lombok.Setter;
import net.minecraft.server.v1_12_R1.MinecraftServer;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import ru.cristalix.core.tab.ITabService;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * Shows the running abuse as a Wada booster card and announces its start and end.
 * Main thread only.
 */
public final class AbuseDisplayService {

    private final ConfigSupplier<AbuseConfig> config;
    private final Set<UUID> readyPlayers = new HashSet<>();

    private Booster card;
    private long cardToken;
    private String shownAbuseId;

    @Setter
    private MessageService messageService;
    private AbuseInvitePayload invite;
    private final Set<UUID> registeredPlayers = new HashSet<>();
    private long inviteEndTime;
    private int inviteRegistered;

    public AbuseDisplayService(ConfigSupplier<AbuseConfig> config) {
        this.config = config;
    }

    public void clientReady(Player player) {
        readyPlayers.add(player.getUniqueId());
        if (card != null) {
            boosterManager().enable(card, player);
        }
        sendInvite(player);
    }

    public void remove(Player player) {
        readyPlayers.remove(player.getUniqueId());
    }

    /**
     * Brings the displayed card in line with the given state.
     */
    public void update(AbuseSnapshot snapshot) {
        AbuseConfig abuseConfig = config.get();
        AbuseProperties running = snapshot.active()
                ? abuseConfig.find(snapshot.getAbuseId()).orElse(null)
                : null;
        String runningId = running == null ? null : running.getId();

        if (java.util.Objects.equals(runningId, shownAbuseId)) {
            return;
        }

        AbuseProperties ended = shownAbuseId == null ? null : abuseConfig.find(shownAbuseId).orElse(null);
        hideCard();
        closeInvite();

        // An arena abuse is shown by its registration popup only, no booster card and no announcement.
        if (ended != null && ended.getEventId() == null) {
            announce(abuseConfig.getEndedMessage(), ended);
        }
        if (running != null) {
            if (running.getEventId() == null) {
                showCard(abuseConfig, running, snapshot);
                announce(abuseConfig.getStartedMessage(), running);
            }
            openInvite(running, snapshot);
        }
        shownAbuseId = runningId;
    }

    /**
     * Shows the roulette animation to every player whose client is ready.
     */
    public void roll(AbuseRollPayload payload) {
        if (messageService == null || payload.getCandidateIds() == null) {
            return;
        }

        AbuseConfig abuseConfig = config.get();
        List<String> titles = new ArrayList<>();
        List<String> banners = new ArrayList<>();
        int winnerIndex = -1;
        String winnerDescription = null;
        String winnerSound = null;
        for (String id : payload.getCandidateIds()) {
            AbuseProperties abuse = abuseConfig.find(id).orElse(null);
            if (abuse == null) {
                continue;
            }
            if (id.equals(payload.getWinnerId())) {
                winnerIndex = titles.size();
                winnerDescription = abuse.getDescription();
                winnerSound = abuse.getRollSound();
            }
            titles.add(abuse.getDisplayName());
            banners.add(abuse.getRollBanner() == null ? "" : abuse.getRollBanner());
        }
        if (winnerIndex < 0) {
            return;
        }

        int winner = winnerIndex;
        String description = winnerDescription;
        String sound = winnerSound;
        resolveName(payload.getInitiator()).thenAccept(name ->
                MinecraftServer.SERVER.postToMainThread(() -> {
                    AbuseRollClientPayload clientPayload = new AbuseRollClientPayload(
                            name, titles, winner, payload.getDurationMillis(), banners, description, sound);
                    for (UUID playerId : readyPlayers) {
                        Player player = Bukkit.getPlayer(playerId);
                        if (player != null) {
                            messageService.send(player, AbuseRollClientPayload.CHANNEL, clientPayload);
                        }
                    }
                })
        );
    }

    private CompletableFuture<String> resolveName(UUID playerId) {
        if (playerId == null) {
            return CompletableFuture.completedFuture("");
        }

        return ITabService.get().getTabView(playerId)
                .getFormattedComponent(playerId)
                .thenApply(component -> component.toLegacyText() + "§r")
                .exceptionally(e -> "");
    }

    private void openInvite(AbuseProperties abuse, AbuseSnapshot snapshot) {
        if (abuse.getEventId() == null || messageService == null) {
            return;
        }

        this.inviteEndTime = snapshot.getEndTime();
        this.invite = new AbuseInvitePayload(abuse.getEventId(), abuse.getDisplayName(), abuse.getDescription(), 0, false, 0,
                abuse.getBanner());
        this.inviteRegistered = 0;
        this.registeredPlayers.clear();
        for (UUID playerId : readyPlayers) {
            Player player = Bukkit.getPlayer(playerId);
            if (player != null) {
                sendInvite(player);
            }
        }
    }

    /**
     * Remembers whether the player is registered, the next invite they get says so.
     */
    public void setRegistered(Player player, boolean registered) {
        if (registered) {
            registeredPlayers.add(player.getUniqueId());
        } else {
            registeredPlayers.remove(player.getUniqueId());
        }
    }

    /**
     * Sets how many players are on the list and shows it to everybody.
     */
    public void updateCounts(int registeredCount) {
        if (invite == null) {
            return;
        }

        this.inviteRegistered = registeredCount;
        for (UUID playerId : readyPlayers) {
            Player player = Bukkit.getPlayer(playerId);
            if (player != null) {
                sendInvite(player);
            }
        }
    }

    private void sendInvite(Player player) {
        if (invite == null || messageService == null) {
            return;
        }

        long remaining = inviteEndTime - System.currentTimeMillis();
        if (remaining <= 0) {
            return;
        }
        messageService.send(player, AbuseInvitePayload.CHANNEL,
                invitePayload(remaining, registeredPlayers.contains(player.getUniqueId())));
    }

    /**
     * Every player gets their own payload: one shared and changed per player could reach a player with the state
     * of another one if the message is serialized later.
     */
    private AbuseInvitePayload invitePayload(long remainingMillis, boolean registered) {
        return new AbuseInvitePayload(invite.getEventId(), invite.getTitle(), invite.getDescription(),
                remainingMillis, registered, inviteRegistered, invite.getBanner());
    }

    private void closeInvite() {
        if (invite == null || messageService == null) {
            invite = null;
            return;
        }

        AbuseInvitePayload closed = invitePayload(0, false);
        registeredPlayers.clear();
        for (UUID playerId : readyPlayers) {
            Player player = Bukkit.getPlayer(playerId);
            if (player != null) {
                messageService.send(player, AbuseInvitePayload.CHANNEL, closed);
            }
        }
        invite = null;
    }

    /**
     * Shows the card with the name of the player who started the abuse, the configured owner when nobody did or the
     * name is not known. The name comes later, so a card that was taken down meanwhile is not shown.
     */
    private void showCard(AbuseConfig abuseConfig, AbuseProperties abuse, AbuseSnapshot snapshot) {
        long token = ++cardToken;
        resolveName(snapshot.getInitiator()).thenAccept(name ->
                MinecraftServer.SERVER.postToMainThread(() -> {
                    if (token == cardToken) {
                        enableCard(name.isEmpty() ? abuseConfig.getOwnerName() : name, abuse, snapshot);
                    }
                }));
    }

    private void enableCard(String owner, AbuseProperties abuse, AbuseSnapshot snapshot) {
        var color = Palette.getByName(abuse.getColor());
        this.card = Booster.builder()
                .title(abuse.getDisplayName())
                .ownerName(owner)
                .description(abuse.getDescription())
                .emoji(abuse.getEmoji())
                .texture(abuse.getTexture())
                .color(color != null ? color : Palette.getByName("ORANGE"))
                .startTimestamp(snapshot.getStartTime())
                .endTimestamp(snapshot.getEndTime())
                .thankingEnabled(false)
                .build();

        for (UUID playerId : readyPlayers) {
            Player player = Bukkit.getPlayer(playerId);
            if (player != null) {
                boosterManager().enable(card, player);
            }
        }
    }

    private void hideCard() {
        cardToken++;
        if (card == null) {
            return;
        }

        for (UUID playerId : readyPlayers) {
            Player player = Bukkit.getPlayer(playerId);
            if (player != null) {
                boosterManager().disable(card, player);
            }
        }
        card = null;
    }

    private void announce(String messageKey, AbuseProperties abuse) {
        if (messageKey == null || messageKey.isEmpty()) {
            return;
        }

        String message = SimulatorI18n.of(messageKey, abuse.getDisplayName());
        for (Player player : Bukkit.getOnlinePlayers()) {
            SimulatorPlayer simulatorPlayer = player.getBungeePlayer();
            if (simulatorPlayer == null) {
                continue;
            }
            NotificationService.send(simulatorPlayer, new Notification()
                    .setMessage(message)
                    .setStoreInHistory(true));
        }
    }

    private static IBoosterManager boosterManager() {
        return Wada.get().getBoosterManager();
    }

}
