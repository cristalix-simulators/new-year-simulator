package dev.jhonnik.newyear.gift.craft;

import dev.jhonnik.newyear.gift.Gift;
import dev.jhonnik.newyear.gift.GiftFactory;
import dev.jhonnik.newyear.gift.config.GiftConfig;
import dev.jhonnik.newyear.gift.config.GiftDefinition;
import dev.jhonnik.newyear.gift.storage.GiftStorageService;
import dev.jhonnik.newyear.player.NewYearPlayer;
import dev.jhonnik.newyear.player.NewYearPlayerService;
import dev.jhonnik.newyear.toy.Toy;
import dev.jhonnik.newyear.wrappingpaper.WrappingPaper;
import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.game.GameObjectService;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.rare.Rarity;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class GiftCraftService {

    public static final int WRAPPING_STEP_COUNT = 5;

    private final ConfigSupplier<GiftConfig> giftConfig;
    private final GameObjectService gameObjectService;
    private final NewYearPlayerService playerService;
    private final GiftStorageService giftStorageService;
    private final GiftFactory giftFactory;

    private final Map<UUID, GiftCraftSession> sessions = new HashMap<>();

    public GiftCraftService(
            ConfigSupplier<GiftConfig> giftConfig,
            GameObjectService gameObjectService,
            NewYearPlayerService playerService,
            GiftStorageService giftStorageService,
            GiftFactory giftFactory
    ) {
        this.giftConfig = giftConfig;
        this.gameObjectService = gameObjectService;
        this.playerService = playerService;
        this.giftStorageService = giftStorageService;
        this.giftFactory = giftFactory;
    }

    public GiftCraftSession open(NewYearPlayer player, int stationLevel) {
        if (stationLevel < 1) {
            throw new IllegalArgumentException("Уровень стана должен быть больше нуля");
        }

        cancel(player);

        GiftCraftSession session = new GiftCraftSession();
        session.setId(UUID.randomUUID());
        session.setPlayerId(player.getId());
        session.setStationLevel(stationLevel);

        sessions.put(player.getId(), session);
        return session;
    }

    public GiftCraftSession getSession(NewYearPlayer player) {
        return sessions.get(player.getId());
    }

    public GiftCraftSession requireSession(NewYearPlayer player, UUID sessionId) {
        GiftCraftSession session = sessions.get(player.getId());

        if (session == null) {
            throw new IllegalStateException("Сессия упаковки подарка не открыта");
        }

        if (!session.getId().equals(sessionId)) {
            throw new IllegalArgumentException("Сессия упаковки не принадлежит игроку");
        }

        return session;
    }

    public GiftCraftSession selectPaper(NewYearPlayer player, UUID sessionId, String paperName) {
        GiftCraftSession session = requireSession(player, sessionId);

        if (session.getStage() != GiftCraftStage.PAPER || session.getReservedPaper() != null) {
            throw new IllegalStateException("Сейчас нельзя выбрать бумагу");
        }

        if (paperName == null || paperName.isBlank()) {
            throw new IllegalArgumentException("Не выбрана упаковочная бумага");
        }

        WrappingPaper paper = player.getInventory()
                .getItems(WrappingPaper.class)
                .stream()
                .filter(item -> paperName.equals(item.getName()))
                .filter(item -> item.getLevel() == session.getStationLevel())
                .filter(item -> item.getQuantity() != null)
                .filter(item -> item.getQuantity().greaterThan(BigNumber.ZERO))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Бумага нужного уровня недоступна"));

        WrappingPaper reservedPaper = gameObjectService.create(paper.getName());
        reservedPaper.setLevel(paper.getLevel());
        reservedPaper.setQuantity(new BigNumber(1));

        paper.setQuantity(paper.getQuantity().subtract(1));

        if (!paper.getQuantity().greaterThan(BigNumber.ZERO)) {
            playerService.takeItem(player, paper);
        }

        session.setReservedPaper(reservedPaper);
        return session;
    }

    public GiftCraftSession selectToy(NewYearPlayer player, UUID sessionId, UUID toyId) {
        GiftCraftSession session = requireSession(player, sessionId);

        if (session.getStage() != GiftCraftStage.TOY || session.getReservedToy() != null) {
            throw new IllegalStateException("Сейчас нельзя выбрать игрушку");
        }

        WrappingPaper paper = session.getReservedPaper();
        if (paper == null) {
            throw new IllegalStateException("Сначала выберите бумагу");
        }
        if (toyId == null) {
            throw new IllegalArgumentException("Не выбрана игрушка");
        }

        Toy toy = player.getInventory()
                .getItems(Toy.class)
                .stream()
                .filter(item -> toyId.equals(item.getId()))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Игрушка недоступна"));

        if (toy.getLevel() != session.getStationLevel()) {
            throw new IllegalArgumentException("Уровень игрушки не подходит стану");
        }
        if (toy.getRarity() != paper.getRarity()) {
            throw new IllegalArgumentException(
                    "Редкость игрушки не совпадает с редкостью бумаги"
            );
        }

        GiftDefinition definition = requireGiftDefinition(paper.getRarity());
        definition.requireLevel(session.getStationLevel());

        if (!giftStorageService.reserveSlot(player, session.getId())) {
            throw new IllegalStateException("На складе нет места для подарка");
        }

        playerService.takeItem(player, toy);
        session.setReservedToy(toy);
        session.setPreviewGift(null);
        return session;
    }

    public GiftCraftSession continueCraft(NewYearPlayer player, UUID sessionId) {
        GiftCraftSession session = requireSession(player, sessionId);

        switch (session.getStage()) {
            case PAPER -> {
                if (session.getReservedPaper() == null) {
                    throw new IllegalStateException("Сначала перетащите бумагу на стол");
                }
                session.setStage(GiftCraftStage.TOY);
            }
            case TOY -> {
                if (session.getReservedToy() == null) {
                    throw new IllegalStateException("Сначала перетащите игрушку на стол");
                }
                session.setStage(GiftCraftStage.WRAPPING);
            }
            default -> throw new IllegalStateException("На этом этапе продолжить нельзя");
        }

        return session;
    }

    public GiftCraftSession completeWrappingStep(NewYearPlayer player, UUID sessionId, int step) {
        GiftCraftSession session = requireSession(player, sessionId);

        if (session.getStage() != GiftCraftStage.WRAPPING) {
            throw new IllegalStateException("Сейчас подарок не упаковывается");
        }

        if (step != session.getCompletedWrappingSteps()) {
            throw new IllegalArgumentException("Этап упаковки уже изменился");
        }

        if (step < 0 || step >= WRAPPING_STEP_COUNT) {
            throw new IllegalArgumentException("Некорректный этап упаковки");
        }

        session.setCompletedWrappingSteps(step + 1);

        if (session.getCompletedWrappingSteps() == WRAPPING_STEP_COUNT) {
            session.setStage(GiftCraftStage.READY);
        }

        return session;
    }

    public GiftCraftSession goBack(NewYearPlayer player, UUID sessionId) {
        GiftCraftSession session = requireSession(player, sessionId);

        switch (session.getStage()) {
            case PAPER -> {
                if (session.getReservedPaper() == null) {
                    throw new IllegalStateException("Вы ещё не выбрали бумагу");
                }
                restorePaper(player, session.getReservedPaper());
                session.setReservedPaper(null);
            }
            case TOY -> {
                if (session.getReservedToy() != null) {
                    returnReservedToy(player, session);
                } else if (session.getReservedPaper() != null) {
                    restorePaper(player, session.getReservedPaper());
                    session.setReservedPaper(null);
                    session.setStage(GiftCraftStage.PAPER);
                } else {
                    throw new IllegalStateException("Нет выбранного предмета для возврата");
                }
            }
            case WRAPPING, READY -> {
                if (session.getReservedToy() == null) {
                    throw new IllegalStateException("В сессии не найдена выбранная игрушка");
                }
                returnReservedToy(player, session);
                session.setStage(GiftCraftStage.TOY);
                session.setCompletedWrappingSteps(0);
            }
        }

        return session;
    }

    public Gift finish(NewYearPlayer player, UUID sessionId) {
        GiftCraftSession session = requireSession(player, sessionId);

        if (session.getStage() != GiftCraftStage.READY) {
            throw new IllegalStateException("Упаковка подарка ещё не завершена");
        }

        WrappingPaper paper = session.getReservedPaper();
        Toy toy = session.getReservedToy();
        if (paper == null || toy == null) {
            throw new IllegalStateException("Не найдены компоненты подарка");
        }

        Gift gift = session.getPreviewGift();
        if (gift == null) {
            GiftDefinition definition = requireGiftDefinition(paper.getRarity());
            definition.requireLevel(session.getStationLevel());
            gift = giftFactory.create(definition, session.getStationLevel(), toy);
            session.setPreviewGift(gift);
        }

        if (!giftStorageService.storeReserved(player, session.getId(), gift)) {
            throw new IllegalStateException("Не удалось поместить подарок на склад");
        }

        sessions.remove(player.getId());
        return gift;
    }

    public void cancel(NewYearPlayer player) {
        GiftCraftSession session = sessions.get(player.getId());

        if (session == null) {
            return;
        }

        if (session.getReservedToy() != null) {
            returnReservedToy(player, session);
        }

        if (session.getReservedPaper() != null) {
            restorePaper(player, session.getReservedPaper());
            session.setReservedPaper(null);
        }

        giftStorageService.releaseSlot(player, session.getId());
        sessions.remove(player.getId(), session);
    }

    private void returnReservedToy(NewYearPlayer player, GiftCraftSession session) {
        Toy toy = session.getReservedToy();

        if (toy == null) {
            return;
        }

        if (!playerService.addItem(player, toy)) {
            throw new IllegalStateException("Не удалось вернуть игрушку в инвентарь");
        }

        session.setReservedToy(null);
        session.setPreviewGift(null);
        session.setCompletedWrappingSteps(0);
        giftStorageService.releaseSlot(player, session.getId());
    }

    private GiftDefinition requireGiftDefinition(Rarity rarity) {
        if (rarity == null) {
            throw new IllegalArgumentException("У бумаги не задана редкость");
        }

        return giftConfig.get().getGifts().stream()
                .filter(definition -> definition.getRarity() == rarity)
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Для редкости " + rarity + " не настроен подарок"));
    }

    private void restorePaper(NewYearPlayer player, WrappingPaper reservedPaper) {
        WrappingPaper existing = player.getInventory()
                .getItems(WrappingPaper.class)
                .stream()
                .filter(item -> item.getName().equals(reservedPaper.getName()))
                .filter(item -> item.getLevel() == reservedPaper.getLevel())
                .filter(item -> item.getQuantity() != null)
                .findFirst()
                .orElse(null);

        if (existing != null) {
            existing.setQuantity(existing.getQuantity().add(1));
            return;
        }

        WrappingPaper restored = gameObjectService.create(reservedPaper.getName());
        restored.setLevel(reservedPaper.getLevel());
        restored.setQuantity(new BigNumber(1));

        if (!playerService.addItem(player, restored)) {
            throw new IllegalStateException("Не удалось вернуть бумагу в инвентарь");
        }
    }
}