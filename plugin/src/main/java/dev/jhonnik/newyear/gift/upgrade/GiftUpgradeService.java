package dev.jhonnik.newyear.gift.upgrade;

import dev.jhonnik.newyear.gift.GiftLockService;
import dev.jhonnik.newyear.stat.NewYearStatistic;
import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.jhonnik.newyear.i18n.NewYearI18n;
import dev.jhonnik.newyear.gift.Gift;
import dev.jhonnik.newyear.gift.upgrade.GiftUpgradePayload.Request;
import dev.jhonnik.newyear.gift.upgrade.GiftUpgradePayload.Result;
import dev.jhonnik.newyear.gift.upgrade.GiftUpgradePayload.View;
import dev.jhonnik.newyear.player.NewYearPlayer;
import dev.jhonnik.newyear.player.NewYearPlayerService;
import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.awakening.AwakeningService;
import dev.matswuuu.simulator.awakening.AwakeningProtectionCatalyst;
import dev.matswuuu.simulator.game.GameObjectService;
import dev.matswuuu.simulator.number.BigNumber;
import org.bukkit.event.Listener;

import java.math.BigDecimal;
import java.util.*;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Collectors;

public final class GiftUpgradeService {

    private static final long OFFER_LIFETIME_NANOS = 30_000_000_000L;
    private static final int REMEMBERED_ATTEMPTS = 64;

    private final GiftLockService giftLocks;
    private final NewYearPlayerService playerService;
    private final MessageService messageService;
    private final AwakeningService awakeningService;
    private final GameObjectService gameObjectService;

    private final Map<UUID, Session> sessions = new HashMap<>();

    public GiftUpgradeService(NewYearPlayerService playerService, MessageService messageService,
                              AwakeningService awakeningService, GameObjectService gameObjectService,
                              GiftLockService giftLocks) {
        this.giftLocks = giftLocks;
        this.playerService = playerService;
        this.messageService = messageService;
        this.awakeningService = awakeningService;
        this.gameObjectService = gameObjectService;
    }

    private static Gift copy(Gift source) {
        Gift gift = new Gift();
        gift.setId(source.getId());
        gift.setName(source.getName());
        gift.setDisplayName(source.getDisplayName());
        gift.setDescription(source.getDescription());
        gift.setDisplay(source.getDisplay());
        gift.setRarity(source.getRarity());
        gift.setPrice(source.getPrice());
        gift.setPriceBonus(source.getPriceBonus());
        gift.setLevel(source.getLevel());
        gift.setToyCondition(source.getToyCondition());
        gift.setToyWeight(source.getToyWeight());
        gift.setToyName(source.getToyName());
        gift.setToyDisplayName(source.getToyDisplayName());
        gift.setToyRarity(source.getToyRarity());
        gift.setWrapping(source.getWrapping());
        return gift;
    }

    public void open(NewYearPlayer player) {
        Session session = new Session();
        sessions.put(player.getId(), session);

        messageService.send(
                player.getPlayer(),
                GiftUpgradePayload.OPEN,
                createView(player, session, null, Result.VIEW, "")
        );
    }

    public void handle(NewYearPlayer player, Request request) {
        if (request == null || request.getRequestId() == null || request.getAction() == null) {
            return;
        }

        Session session = sessions.get(player.getId());

        if (session == null || !Objects.equals(session.id, request.getSessionId())) {
            View response = new View();
            response.setRequestId(request.getRequestId());
            response.setSessionId(request.getSessionId());
            response.setGifts(snapshotInventory(player));
            response.setResult(Result.ERROR);
            response.setMessage(NewYearI18n.GIFT_GIFT_UPGRADE_SERVICE_MENU_OUTDATED);

            messageService.send(
                    player.getPlayer(),
                    GiftUpgradePayload.UPDATE,
                    response
            );
            return;
        }

        switch (request.getAction()) {
            case CLOSE -> destroy(player.getId());

            case REFRESH -> {
                session.offer = null;
                send(player, session, request, Result.VIEW, "");
            }

            case PREVIEW -> preview(player, session, request);

            case UPGRADE -> upgrade(player, session, request);
        }
    }

    private void preview(NewYearPlayer player, Session session, Request request) {
        session.offer = null;
        session.selectedGiftId = request.getGiftId();
        session.useProtectionCatalyst = request.isUseProtectionCatalyst();

        double percent = request.getPercent();
        Gift gift = findGift(player, request.getGiftId());

        if (gift == null) {
            send(
                    player, session, request, Result.ERROR,
                    NewYearI18n.GIFT_GIFT_UPGRADE_SERVICE_GIFT_MISSING
            );
            return;
        }

        if (!GiftUpgradeMath.isPercentInRange(percent)
                || BigDecimal.valueOf(percent).stripTrailingZeros().scale() > 2) {
            send(
                    player,
                    session,
                    request,
                    Result.ERROR,
                    NewYearI18n.GIFT_GIFT_UPGRADE_SERVICE_CHANCE_RANGE
            );
            return;
        }

        if (gift.getPrice() == null
                || !Double.isFinite(gift.getPriceBonus())
                || gift.getFinalPrice().compareTo(BigNumber.ZERO) <= 0) {
            send(
                    player, session, request, Result.ERROR,
                    NewYearI18n.GIFT_GIFT_UPGRADE_SERVICE_CANNOT_UPGRADE
            );
            return;
        }

        Gift source = copy(gift);
        if (session.useProtectionCatalyst && protectionCrystal(player).isEmpty()) {
            session.useProtectionCatalyst = false;
        }
        Gift upgraded = copy(gift);
        upgraded.setPrice(gift.getPrice().multiply(GiftUpgradeMath.priceMultiplier(percent)));

        session.percent = percent;
        session.offer = new Offer(
                UUID.randomUUID(),
                source,
                upgraded,
                percent,
                session.useProtectionCatalyst,
                System.nanoTime()
        );

        send(player, session, request, Result.VIEW, "");
    }

    private void upgrade(NewYearPlayer player, Session session, Request request) {
        Attempt previous = session.attempts.get(request.getRequestId());

        if (previous != null) {
            if (!Objects.equals(previous.giftId(), request.getGiftId())
                    || !Objects.equals(previous.offerId(), request.getOfferId())
                    || previous.useProtectionCatalyst() != request.isUseProtectionCatalyst()) {
                send(
                        player, session, request, Result.ERROR,
                        NewYearI18n.GIFT_GIFT_UPGRADE_SERVICE_INVALID_RETRY
                );
                return;
            }

            send(
                    player, session, request,
                    previous.result(), previous.message()
            );
            return;
        }

        Offer offer = session.offer;
        Gift gift = findGift(player, request.getGiftId());

        if (offer == null
                || !Objects.equals(offer.id(), request.getOfferId())
                || !Objects.equals(offer.source().getId(), request.getGiftId())
                || offer.useProtectionCatalyst() != request.isUseProtectionCatalyst()
                || System.nanoTime() - offer.createdAt() > OFFER_LIFETIME_NANOS) {
            session.offer = null;
            send(
                    player, session, request, Result.ERROR,
                    NewYearI18n.GIFT_GIFT_UPGRADE_SERVICE_OFFER_OUTDATED
            );
            return;
        }

        if (gift == null
                || gift.getPrice().compareTo(offer.source().getPrice()) != 0
                || Double.compare(
                gift.getPriceBonus(),
                offer.source().getPriceBonus()
        ) != 0) {
            session.offer = null;
            send(
                    player, session, request, Result.ERROR,
                    NewYearI18n.GIFT_GIFT_UPGRADE_SERVICE_GIFT_CHANGED
            );
            return;
        }

        if (offer.useProtectionCatalyst()) {
            AwakeningProtectionCatalyst crystal = protectionCrystal(player).orElse(null);
            if (crystal == null) {
                session.offer = null;
                send(player, session, request, Result.ERROR, NewYearI18n.GIFT_PROTECTION_UNAVAILABLE);
                return;
            }
            playerService.takeItem(player, crystal, new BigNumber(1));
        }

        player.incrementStatistic(NewYearStatistic.GIFT_UPGRADE_ATTEMPTS, new BigNumber(1));

        session.offer = null;

        int winningOutcomes = (int) Math.round(offer.percent() * 100.0);

        boolean success = ThreadLocalRandom.current().nextInt(10_000) < winningOutcomes;

        Result result;
        String message;

        if (success) {
            gift.setPrice(offer.preview().getPrice());

            result = Result.SUCCESS;
            message = SimulatorI18n.of(NewYearI18n.GIFT_GIFT_UPGRADE_SERVICE_PRICE_INCREASED, gift.getFinalPrice().getFormatted());
        } else if (offer.useProtectionCatalyst()) {
            result = Result.PROTECTED;
            message = NewYearI18n.GIFT_PROTECTION_USED_FAILURE;
        } else {
            playerService.takeItem(player, gift);

            result = Result.FAILURE;
            message = NewYearI18n.GIFT_GIFT_UPGRADE_SERVICE_UPGRADE_FAILED;
        }

        session.attempts.put(
                request.getRequestId(),
                new Attempt(
                        request.getGiftId(),
                        request.getOfferId(),
                        offer.useProtectionCatalyst(),
                        result,
                        message
                )
        );

        if (session.attempts.size() > REMEMBERED_ATTEMPTS) {
            UUID oldest = session.attempts.keySet().iterator().next();
            session.attempts.remove(oldest);
        }

        send(player, session, request, result, message);
    }

    private void send(
            NewYearPlayer player,
            Session session,
            Request request,
            Result result,
            String message
    ) {
        messageService.send(
                player.getPlayer(),
                GiftUpgradePayload.UPDATE,
                createView(
                        player, session,
                        request.getRequestId(),
                        result, message
                )
        );
    }

    private View createView(
            NewYearPlayer player,
            Session session,
            UUID requestId,
            Result result,
            String message
    ) {
        View view = new View();
        view.setRequestId(requestId);
        view.setSessionId(session.id);
        view.setGifts(snapshotInventory(player));
        view.setSelectedGiftId(session.selectedGiftId);
        view.setPercent(session.percent);
        Optional<AwakeningProtectionCatalyst> crystal = protectionCrystal(player);
        if (crystal.isEmpty()) {
            session.useProtectionCatalyst = false;
        }
        view.setUseProtectionCatalyst(session.useProtectionCatalyst);
        view.setProtectionCatalyst(crystal.orElseGet(() -> awakeningService.getProtectionCatalystName()
                .map(name -> {
                    AwakeningProtectionCatalyst preview = gameObjectService.create(name);
                    preview.setQuantity(BigNumber.ZERO);
                    return preview;
                }).orElse(null)));
        view.setProtectionCrystals(crystal.map(AwakeningProtectionCatalyst::getQuantity).orElse(BigNumber.ZERO));
        view.setResult(result);
        view.setMessage(message);

        if (session.offer != null) {
            view.setOfferId(session.offer.id());
            view.setPreview(copy(session.offer.preview()));
        }

        return view;
    }

    private Gift findGift(NewYearPlayer player, UUID giftId) {
        if (giftId == null) {
            return null;
        }

        return player.getInventory().getItems(Gift.class).stream()
                .filter(gift -> giftId.equals(gift.getId()))
                .filter(gift -> !giftLocks.isLocked(player, gift.getId()))
                .findFirst()
                .orElse(null);
    }

    private Optional<AwakeningProtectionCatalyst> protectionCrystal(NewYearPlayer player) {
        return awakeningService.getProtectionCatalystName()
                .flatMap(name -> player.getInventory().<AwakeningProtectionCatalyst>getItem(name))
                .filter(item -> item.getQuantity() != null && item.getQuantity().greaterThan(BigNumber.ZERO));
    }

    private List<Gift> snapshotInventory(NewYearPlayer player) {
        return player.getInventory().getItems(Gift.class).stream()
                .filter(gift -> !giftLocks.isLocked(player, gift.getId()))
                .sorted((a, b) -> b.getFinalPrice().compareTo(a.getFinalPrice()))
                .map(GiftUpgradeService::copy)
                .collect(Collectors.toList());
    }

    public void destroy(UUID playerId) {
        sessions.remove(playerId);
    }

    private static final class Session {
        private final UUID id = UUID.randomUUID();
        private final Map<UUID, Attempt> attempts = new LinkedHashMap<>();
        private UUID selectedGiftId;
        private double percent = 50.0;
        private boolean useProtectionCatalyst;
        private Offer offer;
    }

    private record Offer(
            UUID id,
            Gift source,
            Gift preview,
            double percent,
            boolean useProtectionCatalyst,
            long createdAt
    ) {
    }

    private record Attempt(
            UUID giftId,
            UUID offerId,
            boolean useProtectionCatalyst,
            Result result,
            String message
    ) {
    }
}
