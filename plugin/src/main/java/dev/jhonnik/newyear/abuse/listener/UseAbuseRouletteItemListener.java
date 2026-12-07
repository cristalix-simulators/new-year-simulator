package dev.jhonnik.newyear.abuse.listener;

import dev.jhonnik.newyear.abuse.AbuseClientService;
import dev.jhonnik.newyear.abuse.AbuseRequestPayload;
import dev.jhonnik.newyear.abuse.AbuseResponse;
import dev.jhonnik.newyear.abuse.AbuseRouletteItem;
import dev.jhonnik.newyear.abuse.AbuseRouletteItemService;
import dev.jhonnik.newyear.abuse.RouletteRefundPayload;
import dev.jhonnik.newyear.i18n.NewYearI18n;
import dev.jhonnik.newyear.player.NewYearPlayer;
import dev.jhonnik.newyear.player.NewYearPlayerService;
import dev.matswuuu.message.MessageService;
import dev.matswuuu.message.PayloadListener;
import dev.matswuuu.simulator.SimulatorPlugin;
import dev.matswuuu.simulator.game.payload.UseItemPayload;
import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.matswuuu.simulator.menu.MenuService;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.util.TimeUtils;
import lombok.extern.slf4j.Slf4j;
import net.minecraft.server.v1_12_R1.MinecraftServer;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import ru.cristalix.core.network.Capability;
import ru.cristalix.core.network.ISocketClient;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

@Slf4j
public class UseAbuseRouletteItemListener implements PayloadListener<UseItemPayload> {

    private static final BigNumber ONE_ITEM = new BigNumber(1);
    private static final long REQUEST_TIMEOUT_SECONDS = 15;

    private final AbuseClientService abuseService;
    private final NewYearPlayerService playerService;
    private final MessageService messageService;
    private final AbuseRouletteItemService rouletteItems;
    private final MenuService menuService;
    private final ISocketClient socketClient;
    private final Set<UUID> activating = new HashSet<>();

    public UseAbuseRouletteItemListener(AbuseClientService abuseService,
                                        NewYearPlayerService playerService,
                                        MessageService messageService,
                                        AbuseRouletteItemService rouletteItems,
                                        MenuService menuService,
                                        ISocketClient socketClient) {
        this.abuseService = abuseService;
        this.playerService = playerService;
        this.messageService = messageService;
        this.rouletteItems = rouletteItems;
        this.menuService = menuService;
        this.socketClient = socketClient;
        socketClient.registerCapabilities(Capability.builder()
                .className(RouletteRefundPayload.class.getName())
                .namespace(SimulatorPlugin.NAMESPACE)
                .notification(true)
                .build());
    }

    @Override
    public @NotNull Class<UseItemPayload> getPayloadType() {
        return UseItemPayload.class;
    }

    @Override
    public String getChannel() {
        return UseItemPayload.CHANNEL;
    }

    @Override
    public void onMessage(@NotNull Player player, UseItemPayload payload) {
        if (!AbuseRouletteItem.TYPE.equals(payload.getItemName())) {
            return;
        }

        NewYearPlayer owner = player.getBungeePlayer();
        if (owner == null || payload.getQuantity() == null || payload.getQuantity().lessThan(1)
                || !(owner.getInventory().getItem(payload.getItemName()).orElse(null) instanceof AbuseRouletteItem item)
                || item.getQuantity().lessThan(1)
                || !activating.add(owner.getId())) {
            respond(player, BigNumber.ZERO);
            return;
        }

        // Reserved before the request: the player may leave or lose the item before the service answers.
        playerService.takeItem(owner, item, ONE_ITEM);

        UUID playerId = owner.getId();
        abuseService.requestWithDetails(AbuseRequestPayload.Action.ACTIVATE, null, false, playerId)
                .orTimeout(REQUEST_TIMEOUT_SECONDS, TimeUnit.SECONDS)
                .whenComplete((response, error) -> MinecraftServer.SERVER.postToMainThread(
                        () -> complete(playerId, response, error)));
    }

    private void complete(UUID playerId, AbuseRequestPayload response, Throwable error) {
        activating.remove(playerId);
        if (error != null) {
            log.warn("Abuse item activation failed. playerId={}", playerId, error);
        }

        Player player = Bukkit.getPlayer(playerId);
        AbuseResponse status = response == null ? null : response.getResponse();
        if (status == AbuseResponse.STARTED) {
            if (player != null) {
                respond(player, ONE_ITEM);
            }
            return;
        }

        refund(player, playerId);
        if (owner(player) != null) {
            long blockedUntil = response == null ? 0 : response.getBlockedUntil();
            menuService.showError(owner(player), errorMessage(status, blockedUntil));
            respond(player, BigNumber.ZERO);
        }
    }

    private static NewYearPlayer owner(Player player) {
        return player == null ? null : player.getBungeePlayer();
    }

    private void refund(Player player, UUID playerId) {
        NewYearPlayer owner = owner(player);
        if (owner != null) {
            rouletteItems.give(owner, 1);
            return;
        }
        socketClient.write(SimulatorPlugin.NAMESPACE, new RouletteRefundPayload(playerId));
    }

    private String errorMessage(AbuseResponse status, long blockedUntil) {
        long remainingMillis = blockedUntil - System.currentTimeMillis();
        if (remainingMillis > 0) {
            String time = TimeUtils.formatClock(TimeUnit.SECONDS, Math.ceilDiv(remainingMillis, 1000L));
            if (status == AbuseResponse.BUSY) {
                return SimulatorI18n.of(NewYearI18n.ABUSE_ITEM_BUSY_TIMED, time);
            }
            if (status == AbuseResponse.COOLDOWN) {
                return SimulatorI18n.of(NewYearI18n.ABUSE_ITEM_COOLDOWN_TIMED, time);
            }
        }
        if (status == AbuseResponse.BUSY) {
            return NewYearI18n.ABUSE_ITEM_BUSY;
        }
        return status == AbuseResponse.COOLDOWN
                ? NewYearI18n.ABUSE_ITEM_COOLDOWN
                : NewYearI18n.ABUSE_ITEM_UNAVAILABLE;
    }

    private void respond(Player player, BigNumber quantity) {
        if (player.isOnline()) {
            messageService.send(player, UseItemPayload.RESPONSE_CHANNEL,
                    new UseItemPayload(AbuseRouletteItem.TYPE, quantity));
        }
    }
}
