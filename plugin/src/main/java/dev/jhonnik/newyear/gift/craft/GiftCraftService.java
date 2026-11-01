package dev.jhonnik.newyear.gift.craft;

import dev.jhonnik.newyear.gift.Gift;
import dev.jhonnik.newyear.gift.GiftFactory;
import dev.jhonnik.newyear.gift.GiftWrapping;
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
import dev.matswuuu.simulator.visual.display.model.ModelDisplay;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class GiftCraftService {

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

    public GiftCraftSession open(NewYearPlayer player, int stationLevel, GiftAssemblySettings settings) {
        if (stationLevel < 1) {
            throw new IllegalArgumentException("Уровень стана должен быть больше нуля");
        }

        cancel(player);

        GiftCraftSession session = new GiftCraftSession();
        session.setId(UUID.randomUUID());
        session.setPlayerId(player.getId());
        session.setStationLevel(stationLevel);
        session.setSettings(settings);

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

        if (session.getStage() != GiftCraftStage.COMPONENTS || session.getReservedPaper() != null) {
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

        if (session.getStage() != GiftCraftStage.COMPONENTS || session.getReservedToy() != null) {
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

    public GiftCraftSession selectWrapping(NewYearPlayer player, UUID sessionId, GiftWrapping wrapping) {
        GiftCraftSession session = requireSession(player, sessionId);
        if (session.getStage() != GiftCraftStage.COMPONENTS) {
            throw new IllegalStateException("Выберите упаковку до начала оборачивания подарка");
        }
        if (wrapping == null || wrapping != wrapping.canonical()) {
            throw new IllegalArgumentException("Не выбран вид упаковки");
        }
        session.setWrapping(wrapping);
        session.setPreviewGift(null);
        return session;
    }

    public GiftCraftSession continueCraft(NewYearPlayer player, UUID sessionId) {
        GiftCraftSession session = requireSession(player, sessionId);

        switch (session.getStage()) {
            case COMPONENTS -> {
                if (session.getReservedPaper() == null || session.getReservedToy() == null)
                    throw new IllegalStateException("Выберите бумагу и игрушку");
                session.setStage(GiftCraftStage.ASSEMBLY);
                session.setCompletedWrappingSteps(0);
                session.setAssemblyPage(0);
                startPage(session);
            }
            case ASSEMBLY -> {
                if (!isPageComplete(session)) {
                    throw new IllegalStateException("Сначала завершите действия этого этапа");
                }
                if (System.currentTimeMillis() < session.getActionAvailableAtMillis())
                    throw new IllegalStateException("Дождитесь завершения анимации");
                if (session.getAssemblyPage() == 2) {
                    throw new IllegalStateException("Подарок уже можно создать");
                }
                session.setAssemblyPage(session.getAssemblyPage() + 1);
                startPage(session);
            }
        }

        return session;
    }

    public GiftCraftSession completeWrappingStep(NewYearPlayer player, GiftCraftActionPayload input) {
        GiftCraftSession session = requireAction(player, input);
        GiftAssemblyStep step = currentStep(session);
        long now = System.currentTimeMillis();
        session.setFeedback(null);
        if (now < session.getActionAvailableAtMillis()) {
            throw new IllegalStateException("Дождитесь завершения анимации");
        }
        if (step == GiftAssemblyStep.PRESS_FORCE) {
            GiftAssemblySettings settings = session.getSettings();
            double minimumSeconds = settings.getPressureMin() / settings.getPressureRise() + settings.getPressureWorkSeconds();
            if (now - session.getPageStartedAtMillis() < Math.ceil(minimumSeconds * 1000)
                    || !Double.isFinite(input.getProgress()) || input.getProgress() < settings.getPressureWorkSeconds()
                    || !Double.isFinite(input.getPressure()) || input.getPressure() < settings.getPressureMin()
                    || input.getPressure() > settings.getPressureMax())
                throw new IllegalArgumentException("Удержите усилие пресса в зеленой зоне");
        }
        if (step == GiftAssemblyStep.ALIGN_BOX && !GiftAssemblyRecipe.isBoxAligned(
                input.getInputX(), input.getInputZ(), session.getSettings().getAlignTolerance())) {
            session.setFeedback("Перенесите коробку в отмеченную область");
            return session;
        }
        if ((step == GiftAssemblyStep.TWIST_LEFT || step == GiftAssemblyStep.TWIST_RIGHT)
                && (!Double.isFinite(input.getProgress()) || input.getProgress() < session.getSettings().getTwistTurns()))
            throw new IllegalArgumentException("Закрутите край полностью");
        if (step == GiftAssemblyStep.STAMP) {
            double phase = ((now - session.getPageStartedAtMillis()) / 1000.0 / session.getSettings().getStampPeriodSeconds()) % 1;
            double pointer = (phase < .5 ? phase * 2 : (1 - phase) * 2) * 100;
            if (pointer < session.getSettings().getStampMin() || pointer > session.getSettings().getStampMax()) {
                session.setFeedback("Поймайте зеленую зону");
                return session;
            }
        }
        session.setCompletedWrappingSteps(session.getCompletedWrappingSteps() + 1);
        session.setActionAvailableAtMillis(now + (step == GiftAssemblyStep.STAMP ? 1000 : 450));
        return session;
    }

    private GiftCraftSession requireAction(NewYearPlayer player, GiftCraftActionPayload input) {
        GiftCraftSession session = requireSession(player, input.getSessionId());
        if (session.getStage() != GiftCraftStage.ASSEMBLY || isPageComplete(session)
                || input.getWrappingStep() != session.getCompletedWrappingSteps())
            throw new IllegalStateException("Этап сборки уже изменился");
        return session;
    }

    public boolean isPageComplete(GiftCraftSession session) {
        return session.getStage() != GiftCraftStage.COMPONENTS
                && session.getCompletedWrappingSteps() >= GiftAssemblyRecipe.pageEnd(session.getWrapping(), session.getAssemblyPage());
    }

    private GiftAssemblyStep currentStep(GiftCraftSession session) {
        return GiftAssemblyRecipe.steps(session.getWrapping())[session.getCompletedWrappingSteps()];
    }

    private void startPage(GiftCraftSession session) {
        long now = System.currentTimeMillis();
        session.setPageStartedAtMillis(now);
        session.setFeedback(null);
        session.setActionAvailableAtMillis(now + 450);
    }

    public GiftCraftSession goBack(NewYearPlayer player, UUID sessionId) {
        GiftCraftSession session = requireSession(player, sessionId);

        switch (session.getStage()) {
            case COMPONENTS -> {
                if (session.getReservedToy() != null) {
                    returnReservedToy(player, session);
                } else if (session.getReservedPaper() != null) {
                    restorePaper(player, session.getReservedPaper());
                    session.setReservedPaper(null);
                } else {
                    throw new IllegalStateException("Нет выбранного предмета для возврата");
                }
            }
            case ASSEMBLY -> {
                if (session.getReservedToy() == null) {
                    throw new IllegalStateException("В сессии не найдена выбранная игрушка");
                }
                returnReservedToy(player, session);
                session.setStage(GiftCraftStage.COMPONENTS);
                session.setCompletedWrappingSteps(0);
                session.setAssemblyPage(0);
            }
        }

        return session;
    }

    public Gift finish(NewYearPlayer player, UUID sessionId) {
        GiftCraftSession session = requireSession(player, sessionId);

        if (session.getStage() != GiftCraftStage.ASSEMBLY || session.getAssemblyPage() != 2 || !isPageComplete(session)) {
            throw new IllegalStateException("Упаковка подарка ещё не завершена");
        }

        if (System.currentTimeMillis() < session.getActionAvailableAtMillis())
            throw new IllegalStateException("Дождитесь завершения анимации");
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
            gift.setWrapping(session.getWrapping());
            giftFactory.normalize(definition, gift);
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

    public Map<GiftWrapping, ModelDisplay> getWrappingModels() {
        return giftConfig.get().getWrappingModels();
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
