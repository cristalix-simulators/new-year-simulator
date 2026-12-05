package dev.jhonnik.newyear.abuse.listener;

import dev.jhonnik.newyear.abuse.AbuseClientService;
import dev.jhonnik.newyear.abuse.AbuseRequestPayload;
import dev.jhonnik.newyear.abuse.AbuseRouletteItem;
import dev.jhonnik.newyear.i18n.NewYearI18n;
import dev.jhonnik.newyear.player.NewYearPlayer;
import dev.jhonnik.newyear.player.NewYearPlayerService;
import dev.matswuuu.message.MessageService;
import dev.matswuuu.message.PayloadListener;
import dev.matswuuu.simulator.game.payload.UseItemPayload;
import dev.matswuuu.simulator.notification.NotificationService;
import dev.matswuuu.simulator.number.BigNumber;
import lombok.extern.slf4j.Slf4j;
import net.minecraft.server.v1_12_R1.MinecraftServer;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

@Slf4j
public class UseAbuseRouletteItemListener implements PayloadListener<UseItemPayload> {

    private static final BigNumber ONE_ITEM = new BigNumber(1);

    private final AbuseClientService abuseService;
    private final NewYearPlayerService playerService;
    private final MessageService messageService;
    private final Set<UUID> activating = new HashSet<>();

    public UseAbuseRouletteItemListener(AbuseClientService abuseService,
                                        NewYearPlayerService playerService,
                                        MessageService messageService) {
        this.abuseService = abuseService;
        this.playerService = playerService;
        this.messageService = messageService;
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

        abuseService.request(AbuseRequestPayload.Action.ACTIVATE, null, false, owner.getId())
                .whenComplete((status, error) -> MinecraftServer.SERVER.postToMainThread(() -> {
                    activating.remove(owner.getId());
                    if (error != null) {
                        log.warn("Abuse item activation failed. playerId={}", owner.getId(), error);
                    }
                    if ("started".equals(status)) {
                        playerService.takeItem(owner, item, ONE_ITEM);
                        respond(player, ONE_ITEM);
                        return;
                    }
                    if (player.isOnline()) {
                        String message = switch (status == null ? "" : status) {
                            case "busy" -> NewYearI18n.ABUSE_ITEM_BUSY;
                            case "cooldown" -> NewYearI18n.ABUSE_ITEM_COOLDOWN;
                            default -> NewYearI18n.ABUSE_ITEM_UNAVAILABLE;
                        };
                        NotificationService.send(owner, message);
                    }
                    respond(player, BigNumber.ZERO);
                }));
    }

    private void respond(Player player, BigNumber quantity) {
        if (player.isOnline()) {
            messageService.send(player, UseItemPayload.RESPONSE_CHANNEL,
                    new UseItemPayload(AbuseRouletteItem.TYPE, quantity));
        }
    }
}
