package dev.jhonnik.newyear.player.inventory;

import dev.jhonnik.newyear.player.NewYearPlayer;
import dev.jhonnik.newyear.player.NewYearPlayerService;
import dev.matswuuu.message.PayloadListener;
import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.player.inventory.DeleteItemsUpdatePayload;
import org.bukkit.entity.Player;
import org.jspecify.annotations.NonNull;

import java.util.Set;
import java.util.UUID;
import java.util.function.BiPredicate;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Deletes the items a player selected on one page of the inventory menu. Which page and which items may go is up
 * to the subclass: the same request channel serves every page, each listener answers only its own.
 *
 * @param <T> the kind of items on the page
 */
public abstract class DeleteInventoryItemsListener<T extends GameObject>
        implements PayloadListener<DeleteItemsUpdatePayload> {

    private final NewYearPlayerService playerService;
    private final String section;
    private final Class<T> itemClass;
    private final Function<T, UUID> idOf;
    private final BiPredicate<NewYearPlayer, T> deletable;

    protected DeleteInventoryItemsListener(
            NewYearPlayerService playerService,
            String section,
            Class<T> itemClass,
            Function<T, UUID> idOf,
            BiPredicate<NewYearPlayer, T> deletable
    ) {
        this.playerService = playerService;
        this.section = section;
        this.itemClass = itemClass;
        this.idOf = idOf;
        this.deletable = deletable;
    }

    @Override
    public @NonNull String getChannel() {
        return "sim:inv-delete";
    }

    @Override
    public @NonNull Class<DeleteItemsUpdatePayload> getPayloadType() {
        return DeleteItemsUpdatePayload.class;
    }

    @Override
    public void onMessage(@NonNull Player bukkitPlayer, @NonNull DeleteItemsUpdatePayload payload) {
        if (!section.equals(payload.getPageId())
                || payload.getItemIds() == null
                || payload.getItemIds().isEmpty()) {
            return;
        }

        NewYearPlayer player = bukkitPlayer.getBungeePlayer();
        if (player == null) {
            return;
        }

        Set<UUID> ids = player.getInventory().getItems(itemClass).stream()
                .filter(item -> deletable.test(player, item))
                .map(idOf)
                .filter(payload.getItemIds()::contains)
                .collect(Collectors.toSet());

        playerService.takeItemsByIds(player, ids);
        afterDelete(player);
    }

    /**
     * Called after the items are taken, the default does nothing.
     */
    protected void afterDelete(NewYearPlayer player) {
    }

}
