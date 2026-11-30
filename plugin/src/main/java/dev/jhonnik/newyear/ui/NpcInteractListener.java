package dev.jhonnik.newyear.ui;

import dev.jhonnik.newyear.NewYearSound;
import dev.jhonnik.newyear.player.NewYearPlayer;
import gg.cristalix.wada.Wada;
import gg.cristalix.wada.component.flexiblenpc.common.FlexibleNPC;
import gg.cristalix.wada.component.flexiblenpc.event.PlayerFlexibleNpcInteractEvent;
import gg.cristalix.wada.component.soundplayer.data.Sound;
import gg.cristalix.wada.component.soundplayer.data.SoundCategory;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * The only listener of clicks on NPCs. A feature registers the metadata key of its NPC and what happens on a click,
 * and every click plays the same sound and checks the player the same way.
 */
public final class NpcInteractListener implements Listener {

    public static final String FORTUNE_WHEEL = "fortune-wheel";
    public static final String CATS = "cats-menu";
    public static final String PATRON = "patron-menu";
    public static final String GIFT_UPGRADE = "gift-upgrade-menu";
    public static final String TOOL_UPGRADE = "tool-upgrade-category";

    private static final float CLICK_VOLUME = 0.6f;

    /**
     * What a feature does when a player clicks its NPC.
     */
    @FunctionalInterface
    public interface NpcAction {

        /**
         * @param player the player who clicked
         * @param value  the value of the metadata key on the NPC, for example a category
         */
        void onClick(NewYearPlayer player, String value);
    }

    private final Map<String, NpcAction> actions = new LinkedHashMap<>();

    /**
     * Makes NPCs with this metadata key run the action on a click.
     */
    public NpcInteractListener register(String metadataKey, NpcAction action) {
        if (actions.putIfAbsent(metadataKey, action) != null) {
            throw new IllegalStateException("The NPC key is registered twice: " + metadataKey);
        }

        return this;
    }

    @EventHandler
    public void onInteract(PlayerFlexibleNpcInteractEvent event) {
        NewYearPlayer player = event.getPlayer().getBungeePlayer();

        if (player == null) {
            return;
        }

        FlexibleNPC npc = event.getNpc();

        for (Map.Entry<String, NpcAction> entry : actions.entrySet()) {
            if (!npc.hasMetadata(entry.getKey())) {
                continue;
            }

            playClickSound(player);
            entry.getValue().onClick(player, npc.getMetadata(entry.getKey()));

            return;
        }
    }

    private void playClickSound(NewYearPlayer player) {
        Wada.get().getSoundPlayer().play(Sound.builder()
                .url(NewYearSound.NPC_CLICK)
                .location(player.getPlayer().getLocation())
                .volume(CLICK_VOLUME)
                .category(SoundCategory.MASTER)
                .build(), player.getPlayer());
    }
}
