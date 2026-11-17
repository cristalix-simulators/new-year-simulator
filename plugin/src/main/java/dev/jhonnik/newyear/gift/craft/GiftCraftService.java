package dev.jhonnik.newyear.gift.craft;

import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.jhonnik.newyear.i18n.NewYearI18n;
import dev.jhonnik.newyear.guide.requirement.GuideActionRequirement;
import dev.jhonnik.newyear.guide.FirstGiftGuide;

import dev.jhonnik.newyear.gift.Gift;
import dev.jhonnik.newyear.gift.GiftFactory;
import dev.jhonnik.newyear.gift.GiftWrapping;
import dev.jhonnik.newyear.gift.config.GiftConfig;
import dev.jhonnik.newyear.gift.config.GiftDefinition;
import dev.jhonnik.newyear.gift.config.persistent.GiftDocument;
import dev.jhonnik.newyear.elf.ElfGiftSettings;
import dev.matswuuu.simulator.game.persistent.GameObjectDocument;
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
import java.util.ArrayList;
import java.util.Comparator;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

public class GiftCraftService {

    private final ConfigSupplier<GiftConfig> giftConfig;
    private final GameObjectService gameObjectService;
    private final NewYearPlayerService playerService;
    private final GiftFactory giftFactory;

    private final Map<UUID, GiftCraftSession> sessions = new HashMap<>();
    private final Map<UUID, GiftCraftSession> finishedSessions = new HashMap<>();

    public GiftCraftService(
            ConfigSupplier<GiftConfig> giftConfig,
            GameObjectService gameObjectService,
            NewYearPlayerService playerService,
            GiftFactory giftFactory
    ) {
        this.giftConfig = giftConfig;
        this.gameObjectService = gameObjectService;
        this.playerService = playerService;
        this.giftFactory = giftFactory;
    }

    public GiftCraftSession open(NewYearPlayer player, int stationLevel, GiftAssemblySettings settings) {
        if (stationLevel < 1) {
            throw new IllegalArgumentException(NewYearI18n.GIFT_GIFT_CRAFT_SERVICE_STATION_LEVEL_POSITIVE);
        }

        cancel(player);

        if (FirstGiftGuide.isStage(player, "gift-crafting")) {
            if (stationLevel != 1) {
                throw new IllegalArgumentException(NewYearI18n.GIFT_TUTORIAL_STATION_REQUIRED);
            }
        }

        GiftCraftSession session = new GiftCraftSession();
        session.setId(UUID.randomUUID());
        session.setPlayerId(player.getId());
        session.setStationLevel(stationLevel);
        session.setSettings(settings);
        GiftWrapping[] wrappings = GiftWrapping.assemblyTypes();
        session.setWrapping(wrappings[ThreadLocalRandom.current().nextInt(wrappings.length)]);

        sessions.put(player.getId(), session);
        return session;
    }

    public GiftCraftSession getSession(NewYearPlayer player) {
        return sessions.get(player.getId());
    }

    public GiftCraftSession requireSession(NewYearPlayer player, UUID sessionId) {
        GiftCraftSession session = sessions.get(player.getId());

        if (session == null) {
            throw new IllegalStateException(NewYearI18n.GIFT_GIFT_CRAFT_SERVICE_SESSION_NOT_OPEN);
        }

        if (!session.getId().equals(sessionId)) {
            throw new IllegalArgumentException(NewYearI18n.GIFT_GIFT_CRAFT_SERVICE_SESSION_NOT_OWNED);
        }

        return session;
    }

    public List<WrappingPaper> getAvailablePapers(NewYearPlayer player, GiftCraftSession session, Rarity rarity) {
        return player.getInventory()
                .getItems(WrappingPaper.class)
                .stream()
                .filter(paper -> paper.getLevel() == session.getStationLevel())
                .filter(paper -> !FirstGiftGuide.isStage(player, "gift-crafting") || paper.getRarity() == Rarity.COMMON)
                .filter(paper -> paper.getQuantity() != null)
                .filter(paper -> paper.getQuantity().greaterThan(BigNumber.ZERO))
                .filter(paper -> rarity == null || paper.getRarity() == rarity)
                .toList();
    }

    public List<Toy> getAvailableToys(NewYearPlayer player, GiftCraftSession session, Rarity rarity) {
        return player.getInventory()
                .getItems(Toy.class)
                .stream()
                .filter(toy -> toy.getLevel() == session.getStationLevel())
                .filter(toy -> !FirstGiftGuide.isStage(player, "gift-crafting") || toy.getRarity() == Rarity.COMMON)
                .filter(toy -> rarity == null || toy.getRarity() == rarity)
                .toList();
    }

    private void reserveComponents(NewYearPlayer player, GiftCraftSession session, String paperName, UUID toyId) {
        if (session.getReservedPaper() != null || session.getReservedToy() != null) {
            throw new IllegalStateException(NewYearI18n.GIFT_GIFT_CRAFT_SERVICE_COMPONENTS_ALREADY_SELECTED);
        }
        if (paperName == null || paperName.isBlank()) {
            throw new IllegalArgumentException(NewYearI18n.GIFT_GIFT_CRAFT_SERVICE_PAPER_NOT_SELECTED);
        }
        if (toyId == null) {
            throw new IllegalArgumentException(NewYearI18n.GIFT_GIFT_CRAFT_SERVICE_TOY_NOT_SELECTED);
        }

        WrappingPaper paper = getAvailablePapers(player, session, null)
                .stream()
                .filter(item -> paperName.equals(item.getName()))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException(NewYearI18n.GIFT_GIFT_CRAFT_SERVICE_PAPER_UNAVAILABLE));

        Toy toy = player.getInventory()
                .getItems(Toy.class)
                .stream()
                .filter(item -> toyId.equals(item.getId()))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException(NewYearI18n.GIFT_GIFT_CRAFT_SERVICE_TOY_UNAVAILABLE));

        if (toy.getLevel() != session.getStationLevel()) {
            throw new IllegalArgumentException(NewYearI18n.GIFT_GIFT_CRAFT_SERVICE_TOY_LEVEL_MISMATCH);
        }
        if (toy.getRarity() != paper.getRarity()) {
            throw new IllegalArgumentException(NewYearI18n.GIFT_GIFT_CRAFT_SERVICE_RARITY_MISMATCH);
        }

        GiftDefinition definition = requireGiftDefinition(paper.getRarity());
        definition.requireLevel(session.getStationLevel());

        requireGiftSlot(player);

        WrappingPaper reservedPaper = gameObjectService.create(paper.getName());
        reservedPaper.setLevel(paper.getLevel());
        reservedPaper.setQuantity(new BigNumber(1));

        paper.setQuantity(paper.getQuantity().subtract(1));

        if (!paper.getQuantity().greaterThan(BigNumber.ZERO)) {
            playerService.takeItem(player, paper);
        }

        playerService.takeItem(player, toy);

        session.setReservedPaper(reservedPaper);
        session.setReservedToy(toy);
        session.setPreviewGift(null);
    }

    public GiftCraftSession continueCraft(NewYearPlayer player, GiftCraftActionPayload input) {
        GiftCraftSession session = requireSession(player, input.getSessionId());

        switch (session.getStage()) {
            case COMPONENTS -> {
                reserveComponents(player, session, input.getPaperName(), input.getToyId());
                session.setStage(GiftCraftStage.ASSEMBLY);
                session.setCompletedWrappingSteps(0);
                session.setAssemblyPage(0);
                startPage(session);
            }
            case ASSEMBLY -> {
                if (!isPageComplete(session)) {
                    throw new IllegalStateException(NewYearI18n.GIFT_GIFT_CRAFT_SERVICE_FINISH_STAGE_FIRST);
                }
                if (System.currentTimeMillis() < session.getActionAvailableAtMillis())
                    throw new IllegalStateException(NewYearI18n.GIFT_GIFT_CRAFT_SERVICE_WAIT_ANIMATION);
                if (session.getAssemblyPage() == 2) {
                    throw new IllegalStateException(NewYearI18n.GIFT_GIFT_CRAFT_SERVICE_GIFT_READY);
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
            throw new IllegalStateException(NewYearI18n.GIFT_GIFT_CRAFT_SERVICE_WAIT_ANIMATION);
        }
        if (step == GiftAssemblyStep.PRESS_FORCE) {
            GiftAssemblySettings settings = session.getSettings();
            double minimumSeconds = settings.getPressureMin() / settings.getPressureRise() + settings.getPressureWorkSeconds();
            if (now - session.getPageStartedAtMillis() < Math.ceil(minimumSeconds * 1000)
                    || !Double.isFinite(input.getProgress()) || input.getProgress() < settings.getPressureWorkSeconds()
                    || !Double.isFinite(input.getPressure()) || input.getPressure() < settings.getPressureMin()
                    || input.getPressure() > settings.getPressureMax())
                throw new IllegalArgumentException(NewYearI18n.GIFT_GIFT_CRAFT_SERVICE_HOLD_PRESS_GREEN);
        }
        if (step == GiftAssemblyStep.ALIGN_BOX && !GiftAssemblyRecipe.isBoxAligned(
                input.getInputX(), input.getInputZ(), session.getSettings().getAlignTolerance())) {
            session.setFeedback(NewYearI18n.GIFT_GIFT_CRAFT_SERVICE_MOVE_BOX_TO_AREA);
            return session;
        }
        if ((step == GiftAssemblyStep.TWIST_LEFT || step == GiftAssemblyStep.TWIST_RIGHT)
                && (!Double.isFinite(input.getProgress()) || input.getProgress() < session.getSettings().getTwistTurns()))
            throw new IllegalArgumentException(NewYearI18n.GIFT_GIFT_CRAFT_SERVICE_TWIST_EDGE_FULLY);
        if (step == GiftAssemblyStep.STAMP) {
            double phase = ((now - session.getPageStartedAtMillis()) / 1000.0 / session.getSettings().getStampPeriodSeconds()) % 1;
            double pointer = (phase < .5 ? phase * 2 : (1 - phase) * 2) * 100;
            if (pointer < session.getSettings().getStampMin() || pointer > session.getSettings().getStampMax()) {
                session.setFeedback(NewYearI18n.GIFT_GIFT_CRAFT_MENU_CATCH_GREEN_ZONE);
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
            throw new IllegalStateException(NewYearI18n.GIFT_GIFT_CRAFT_SERVICE_STAGE_CHANGED);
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

    public Gift finish(NewYearPlayer player, UUID sessionId) {
        GiftCraftSession session = requireSession(player, sessionId);

        if (session.getStage() != GiftCraftStage.ASSEMBLY || session.getAssemblyPage() != 2 || !isPageComplete(session)) {
            throw new IllegalStateException(NewYearI18n.GIFT_GIFT_CRAFT_SERVICE_WRAPPING_NOT_FINISHED);
        }

        if (System.currentTimeMillis() < session.getActionAvailableAtMillis())
            throw new IllegalStateException(NewYearI18n.GIFT_GIFT_CRAFT_SERVICE_WAIT_ANIMATION);
        WrappingPaper paper = session.getReservedPaper();
        Toy toy = session.getReservedToy();
        if (paper == null || toy == null) {
            throw new IllegalStateException(NewYearI18n.GIFT_GIFT_CRAFT_SERVICE_COMPONENTS_NOT_FOUND);
        }

        Gift gift = session.getPreviewGift();
        if (gift == null) {
            GiftDefinition definition = requireGiftDefinition(paper.getRarity());
            gift = createGift(definition, session.getStationLevel(), toy, session.getWrapping());
            session.setPreviewGift(gift);
        }

        requireGiftSlot(player);

        if (!playerService.addItem(player, gift)) {
            throw new IllegalStateException(NewYearI18n.GIFT_GIFT_CRAFT_SERVICE_GIFT_TO_INVENTORY_FAILED);
        }

        sessions.remove(player.getId());
        finishedSessions.put(player.getId(), session);
        player.incrementStatistic(GuideActionRequirement.GIFTS_CRAFTED, new BigNumber(1));
        player.getCraftDelivery().onCrafted(gift);
        return gift;
    }

    public GiftCraftSession restart(NewYearPlayer player, UUID finishedSessionId, GiftAssemblySettings settings) {
        GiftCraftSession finished = finishedSessions.get(player.getId());

        if (finished == null || !finished.getId().equals(finishedSessionId)) {
            throw new IllegalStateException(NewYearI18n.GIFT_GIFT_CRAFT_SERVICE_SESSION_NOT_FINISHED);
        }

        finishedSessions.remove(player.getId());
        return open(player, finished.getStationLevel(), settings);
    }

    public void cancel(NewYearPlayer player) {
        finishedSessions.remove(player.getId());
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

        sessions.remove(player.getId(), session);
    }

    private void returnReservedToy(NewYearPlayer player, GiftCraftSession session) {
        Toy toy = session.getReservedToy();

        if (toy == null) {
            return;
        }

        if (!playerService.addItem(player, toy)) {
            throw new IllegalStateException(NewYearI18n.GIFT_GIFT_CRAFT_SERVICE_TOY_RETURN_FAILED);
        }

        session.setReservedToy(null);
        session.setPreviewGift(null);
        session.setCompletedWrappingSteps(0);
    }

    private void requireGiftSlot(NewYearPlayer player) {
        if (getAvailableGiftSlots(player) == 0) {
            throw new IllegalStateException(NewYearI18n.GIFT_GIFT_CRAFT_SERVICE_NO_INVENTORY_SPACE);
        }
    }

    public int getAvailableGiftSlots(NewYearPlayer player) {
        return Math.max(0, player.getInventory().getLimit(Gift.TYPE)
                - player.getInventory().getItems(Gift.class).size());
    }

    public List<GiftDocument> reserveAutomaticGifts(NewYearPlayer player, int level, int maximum, ElfGiftSettings preferences) {
        int count = Math.min(maximum, getAvailableGiftSlots(player));
        if (count <= 0) {
            return List.of();
        }

        ElfGiftSettings settings = preferences.copy();
        Comparator<Toy> rarity = Comparator.comparing(Toy::getRarity);
        Comparator<Toy> bonus = Comparator.comparingDouble(giftFactory::calculatePriceBonus);
        if (settings.isRareFirst()) {
            rarity = rarity.reversed();
        }
        if (settings.isBestBonusFirst()) {
            bonus = bonus.reversed();
        }
        List<Toy> toys = player.getInventory().getItems(Toy.class).stream()
                .filter(toy -> toy.getLevel() == level)
                .filter(toy -> settings.getAllowedRarities().contains(toy.getRarity()))
                .sorted(rarity.thenComparing(bonus).thenComparing(Toy::getId))
                .toList();
        List<WrappingPaper> papers = player.getInventory().getItems(WrappingPaper.class).stream()
                .filter(paper -> paper.getLevel() == level && paper.getQuantity() != null)
                .toList();
        Map<WrappingPaper, Integer> requiredPaper = new IdentityHashMap<>();
        List<Toy> reservedToys = new ArrayList<>();
        List<GiftDocument> gifts = new ArrayList<>();
        GiftWrapping[] wrappings = GiftWrapping.assemblyTypes();

        for (Toy toy : toys) {
            if (gifts.size() >= count) {
                break;
            }
            WrappingPaper paper = papers.stream()
                    .filter(candidate -> candidate.getRarity() == toy.getRarity())
                    .filter(candidate -> candidate.getQuantity().greaterThan(requiredPaper.getOrDefault(candidate, 0)))
                    .findFirst().orElse(null);
            GiftDefinition definition = giftConfig.get().getGifts().stream()
                    .filter(candidate -> candidate.getRarity() == toy.getRarity())
                    .filter(candidate -> candidate.getLevels().stream().anyMatch(entry -> entry.getLevel() == level))
                    .findFirst().orElse(null);
            if (paper == null || definition == null) {
                continue;
            }
            GiftWrapping wrapping = wrappings[ThreadLocalRandom.current().nextInt(wrappings.length)];
            Gift gift = createGift(definition, level, toy, wrapping);
            gifts.add(GameObjectDocument.from(gift));
            reservedToys.add(toy);
            requiredPaper.merge(paper, 1, Integer::sum);
        }

        for (Map.Entry<WrappingPaper, Integer> entry : requiredPaper.entrySet()) {
            WrappingPaper paper = entry.getKey();
            paper.setQuantity(paper.getQuantity().subtract(entry.getValue()));
            if (!paper.getQuantity().greaterThan(BigNumber.ZERO)) {
                playerService.takeItem(player, paper);
            }
        }
        for (Toy toy : reservedToys) {
            playerService.takeItem(player, toy);
        }
        return gifts;
    }

    public boolean deliverAutomaticGift(NewYearPlayer player, GiftDocument document) {
        if (getAvailableGiftSlots(player) == 0) {
            return false;
        }
        Gift gift = GameObjectDocument.to(document);
        gameObjectService.normalize(gift);
        if (!playerService.addItem(player, gift)) {
            return false;
        }
        player.incrementStatistic(GuideActionRequirement.GIFTS_CRAFTED, new BigNumber(1));
        player.getCraftDelivery().onCrafted(gift);
        return true;
    }

    private Gift createGift(GiftDefinition definition, int level, Toy toy, GiftWrapping wrapping) {
        definition.requireLevel(level);
        Gift gift = giftFactory.create(definition, level, toy);
        gift.setWrapping(wrapping);
        giftFactory.normalize(definition, gift);
        return gift;
    }

    public Map<GiftWrapping, ModelDisplay> getWrappingModels() {
        return giftConfig.get().getWrappingModels();
    }

    private GiftDefinition requireGiftDefinition(Rarity rarity) {
        if (rarity == null) {
            throw new IllegalArgumentException(NewYearI18n.GIFT_GIFT_CRAFT_SERVICE_PAPER_RARITY_MISSING);
        }

        return giftConfig.get().getGifts().stream()
                .filter(definition -> definition.getRarity() == rarity)
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException(SimulatorI18n.of(NewYearI18n.GIFT_GIFT_CRAFT_SERVICE_GIFT_NOT_CONFIGURED, rarity)));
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
            throw new IllegalStateException(NewYearI18n.GIFT_GIFT_CRAFT_SERVICE_PAPER_RETURN_FAILED);
        }
    }
}
