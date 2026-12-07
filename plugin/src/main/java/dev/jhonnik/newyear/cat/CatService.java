package dev.jhonnik.newyear.cat;

import dev.jhonnik.newyear.NewYearResource;
import dev.jhonnik.newyear.i18n.NewYearI18n;
import dev.jhonnik.newyear.cat.config.CatConfig;
import dev.jhonnik.newyear.cat.config.CatDefinition;
import dev.jhonnik.newyear.player.NewYearPlayer;
import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.donate.DonateService;
import dev.matswuuu.simulator.menu.exception.MenuException;
import dev.matswuuu.simulator.player.SimulatorPlayerService;
import lombok.extern.slf4j.Slf4j;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import ru.cristalix.core.CoreApi;
import ru.cristalix.core.statistic.IPlayerStatisticService;
import ru.cristalix.core.statistic.StatisticPeriod;

import java.util.*;

@Slf4j
public final class CatService {

    private final ConfigSupplier<CatConfig> config;
    private final SimulatorPlayerService<?> playerService;
    private final MessageService messageService;
    private final DonateService donateService;

    private final Map<UUID, Long> revisions = new HashMap<>();

    public CatService(
            ConfigSupplier<CatConfig> config,
            SimulatorPlayerService<?> playerService,
            MessageService messageService,
            DonateService donateService
    ) {
        this.config = config;
        this.playerService = playerService;
        this.messageService = messageService;
        this.donateService = donateService;
    }

    public boolean isEnabled() {
        return config.get().isEnabled();
    }

    public Optional<String> findByProductId(String productId) {
        if (productId == null) return Optional.empty();

        return config.get().getCats().entrySet().stream()
                .filter(entry ->
                        entry.getValue().getSource() == CatPayload.Source.DONATE
                                && productId.equals(entry.getValue().getProductId()))
                .map(Map.Entry::getKey)
                .findFirst();
    }

    public void handle(NewYearPlayer player, CatPayload.Request request) {
        requireMainThread();

        String error = null;

        try {
            CatConfig current = config.get();

            if (request.getAction() != CatPayload.Action.STATE
                    && request.getAction() != CatPayload.Action.UNEQUIP
                    && !current.isEnabled()) {
                throw new MenuException(NewYearI18n.CAT_CAT_SERVICE_CATS_UNAVAILABLE);
            }

            switch (request.getAction()) {
                case STATE -> {
                }

                case BUY -> {
                    CatDefinition cat = requireCat(current, request.getCatId());

                    if (cat.getSource() != CatPayload.Source.SNOWFLAKES) {
                        throw new MenuException(NewYearI18n.CAT_CAT_SERVICE_OTHER_SOURCE);
                    }

                    if (player.getCats().getOwned().contains(request.getCatId())) {
                        break;
                    }

                    if (request.getQuotedPrice() != cat.getPrice()) {
                        throw new MenuException(NewYearI18n.CAT_CAT_SERVICE_PRICE_CHANGED);
                    }

                    Map<String, Long> cost = Collections.singletonMap(NewYearResource.SNOWFLAKES, cat.getPrice());

                    if (!playerService.hasEnoughItems(player, cost)) {
                        throw new MenuException(NewYearI18n.COMMON_NOT_ENOUGH_SNOWFLAKES);
                    }

                    playerService.takeItems(player, cost);
                    player.getCats().getOwned().add(request.getCatId());
                }

                case EQUIP -> {
                    requireCat(current, request.getCatId());

                    if (!player.getCats().getOwned().contains(request.getCatId())) {
                        throw new MenuException(NewYearI18n.CAT_CAT_SERVICE_NOT_OWNED);
                    }

                    player.getCats().setEquippedId(request.getCatId());
                }

                case UNEQUIP -> {
                    if (Objects.equals(player.getCats().getEquippedId(), request.getCatId())) {
                        player.getCats().setEquippedId(null);
                    }
                }
            }
        } catch (MenuException exception) {
            error = exception.getMessage();
        } catch (RuntimeException exception) {
            error = NewYearI18n.COMMON_ACTION_FAILED;

            log.error(
                    "Failed to handle cat action. playerId={}, action={}, catId={}",
                    player.getId(),
                    request.getAction(),
                    request.getCatId(),
                    exception
            );
        }

        sendState(player, request.getRequestId(), error);

    }

    public boolean grant(NewYearPlayer player, String catId) {
        requireMainThread();
        requireCat(config.get(), catId);

        boolean added = player.getCats().getOwned().add(catId);

        if (added) {
            sendState(player, null, null);
        }

        return added;

    }

    public void reload() {
        requireMainThread();

        for (Player bukkitPlayer : Bukkit.getOnlinePlayers()) {
            NewYearPlayer player = bukkitPlayer.getBungeePlayer();

            if (player != null && player.isModsLoaded()) {
                sendState(player, null, null);

            }
        }
    }

    private CatDefinition requireCat(CatConfig current, String id) {
        CatDefinition cat = id == null ? null : current.getCats().get(id);

        if (cat == null) {
            throw new MenuException(NewYearI18n.CAT_CAT_SERVICE_CAT_UNAVAILABLE_NOW);
        }

        return cat;
    }

    public void sendDeliveredGifts(UUID playerId) {
        Player recipient = Bukkit.getPlayer(playerId);
        if (recipient != null) {
            messageService.send(recipient, CatPayload.DELIVERED_GIFTS_CHANNEL, getDeliveredGifts(playerId));
        }
    }

    private long getDeliveredGifts(UUID playerId) {
        var document = CoreApi.get().getService(IPlayerStatisticService.class)
                .requestCachedStatistic(playerId, StatisticPeriod.ALL);
        Number count = document == null ? null : document.get("gift", Number.class);
        return count == null ? 0 : count.longValue();
    }

    private void sendState(NewYearPlayer player, UUID requestId, String error) {
        Player recipient = player.getPlayer();

        if (recipient == null || !recipient.isOnline() || !player.isModsLoaded()) {
            return;
        }

        CatConfig current = config.get();
        CatPayload state = new CatPayload();

        state.setRequestId(requestId);
        state.setPlayerId(player.getId());
        state.setRevision(revisions.merge(player.getId(), 1L, Long::sum));

        state.setBalance(player.requireResource(NewYearResource.SNOWFLAKES).getValue().getFormatted());
        state.setError(error);
        state.setFlowersCollected(player.getStatistic(CatPayload.FLOWERS_STAT).toLong());
        state.setWoodCollected(player.getStatistic(CatPayload.WOOD_STAT).toLong());
        state.setGiftsDelivered(getDeliveredGifts(player.getId()));

        if (current.isEnabled()) {
            String equippedId = player.getCats().getEquippedId();

            if (player.getCats().getOwned().contains(equippedId) && current.getCats().containsKey(equippedId)) {
                state.setEquippedCatId(equippedId);
            }

            for (Map.Entry<String, CatDefinition> entry : current.getCats().entrySet()) {
                CatDefinition cat = entry.getValue();

                state.getCats().add(new CatPayload.Cat(
                        entry.getKey(),
                        cat.getTitle(),
                        cat.getTexture(),
                        cat.getFrames(),
                        cat.getFrameDurationMs(),
                        cat.getSource(),
                        cat.getSource() == CatPayload.Source.DONATE
                                ? donateService.getPrice(player, cat.getProductId(), 1)
                                : cat.getPrice(),
                        cat.getDescription(),
                        cat.getProductId(),
                        player.getCats().getOwned().contains(entry.getKey()),
                        cat.getSource() == CatPayload.Source.SNOWFLAKES
                                && playerService.hasEnoughItems(player, Collections.singletonMap(NewYearResource.SNOWFLAKES, cat.getPrice()))
                ));
            }
        }

        messageService.send(recipient, CatPayload.CHANNEL, state);
    }

    public void forget(UUID playerId) {
        requireMainThread();
        revisions.remove(playerId);
    }

    private static void requireMainThread() {
        if (!Bukkit.isPrimaryThread()) {
            throw new IllegalStateException("Cat operations must run on the Bukkit main thread");
        }
    }
}
