package dev.jhonnik.newyear.gift.delivery;

import dev.jhonnik.newyear.player.NewYearPlayer;
import dev.jhonnik.newyear.player.NewYearPlayerSettings;
import dev.matswuuu.message.MessageService;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffectType;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;

final class GiftVisualService {
    private static final double VIEW_DISTANCE_SQUARED = 96 * 96;
    private final MessageService messageService;
    private final Function<NewYearPlayer, GiftVisualPayload.View> stateSource;
    private final Set<UUID> recipients = new HashSet<>();

    GiftVisualService(MessageService messageService, Function<NewYearPlayer, GiftVisualPayload.View> stateSource) {
        this.messageService = messageService;
        this.stateSource = stateSource;
    }

    void sync() {
        Map<Player, GiftVisualPayload.View> actors = new LinkedHashMap<>();
        Set<UUID> online = new HashSet<>();
        for (Player owner : Bukkit.getOnlinePlayers()) {
            online.add(owner.getUniqueId());
            NewYearPlayer player = owner.getBungeePlayer();
            if (player != null) {
                GiftVisualPayload.View view = stateSource.apply(player);
                if (view != null) actors.put(owner, view);
            }
        }
        recipients.retainAll(online);
        for (Player viewer : Bukkit.getOnlinePlayers()) {
            NewYearPlayer player = viewer.getBungeePlayer();
            if (player == null) continue;
            NewYearPlayerSettings settings = player.getSettings();
            List<GiftVisualPayload.View> visible = new ArrayList<>();
            if (!settings.isHidePlayers() && settings.isShowOtherGiftThrows()) {
                for (Map.Entry<Player, GiftVisualPayload.View> actor : actors.entrySet()) {
                    Player owner = actor.getKey();
                    if (!owner.getUniqueId().equals(viewer.getUniqueId())
                            && owner.getWorld().equals(viewer.getWorld())
                            && viewer.canSee(owner)
                            && !owner.hasPotionEffect(PotionEffectType.INVISIBILITY)
                            && owner.getLocation().distanceSquared(viewer.getLocation()) <= VIEW_DISTANCE_SQUARED) {
                        visible.add(actor.getValue());
                    }
                }
            }
            boolean wasReceiving = recipients.remove(viewer.getUniqueId());
            if (!visible.isEmpty() || wasReceiving) {
                messageService.send(viewer, GiftVisualPayload.CHANNEL, new GiftVisualPayload(visible));
                if (!visible.isEmpty()) recipients.add(viewer.getUniqueId());
            }
        }
    }
}
