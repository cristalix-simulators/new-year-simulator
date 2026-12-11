package dev.jhonnik.newyear.gift.craft.menu;

import dev.jhonnik.newyear.i18n.NewYearI18n;
import dev.jhonnik.newyear.NewYearChannel;
import dev.jhonnik.newyear.gift.Gift;
import dev.jhonnik.newyear.gift.craft.GiftCraftAction;
import dev.jhonnik.newyear.gift.craft.GiftCraftActionPayload;
import dev.jhonnik.newyear.gift.craft.GiftCraftFinishedPayload;
import dev.jhonnik.newyear.gift.craft.GiftCraftItemsPayload;
import dev.jhonnik.newyear.gift.craft.GiftCraftMenuPayload;
import dev.jhonnik.newyear.gift.craft.GiftCraftService;
import dev.jhonnik.newyear.gift.craft.GiftCraftSession;
import dev.jhonnik.newyear.gift.craft.GiftCraftStage;
import dev.jhonnik.newyear.gift.craft.config.GiftCraftConfig;
import dev.jhonnik.newyear.gift.sleigh.SleighService;
import dev.jhonnik.newyear.player.NewYearPlayer;
import dev.jhonnik.newyear.toy.Toy;
import dev.jhonnik.newyear.wrappingpaper.WrappingPaper;
import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.menu.MenuService;
import dev.matswuuu.simulator.util.LazyLoadingUtils;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class GiftCraftMenu {

    /** Five rows of the six columns of the catalog: more than it shows at once, so it can scroll to load more. */
    private static final int PAGE_SIZE = 30;

    private final GiftCraftService craftService;
    private final MessageService messageService;
    private final ConfigSupplier<GiftCraftConfig> craftConfig;
    private final MenuService menuService;
    private final SleighService sleighService;

    public GiftCraftMenu(
            GiftCraftService craftService,
            MessageService messageService,
            ConfigSupplier<GiftCraftConfig> craftConfig,
            MenuService menuService,
            SleighService sleighService
    ) {
        this.craftService = craftService;
        this.messageService = messageService;
        this.craftConfig = craftConfig;
        this.menuService = menuService;
        this.sleighService = sleighService;

        messageService.registerListener(
                NewYearChannel.GIFT_CRAFT_ACTION,
                GiftCraftActionPayload.class,
                this::handleAction
        );
        messageService.registerListener(
                NewYearChannel.GIFT_CRAFT_ITEMS_REQUEST,
                GiftCraftItemsPayload.class,
                this::handleItemsRequest
        );
    }

    public void open(NewYearPlayer player, int stationLevel) {
        GiftCraftSession session = craftService.open(player, stationLevel, craftConfig.get().getAssembly());

        messageService.send(
                player.getPlayer(),
                NewYearChannel.OPEN_GIFT_CRAFT_MENU,
                createPayload(player, session)
        );
    }

    private void handleAction(Player bukkitPlayer, GiftCraftActionPayload payload) {
        NewYearPlayer player = bukkitPlayer.getBungeePlayer();

        if (player == null || payload == null || payload.getSessionId() == null || payload.getAction() == null) {
            return;
        }

        try {
            if (payload.getAction() == GiftCraftAction.RESTART) {
                GiftCraftSession session = craftService.restart(
                        player, payload.getSessionId(), craftConfig.get().getAssembly()
                );
                messageService.send(
                        player.getPlayer(),
                        NewYearChannel.OPEN_GIFT_CRAFT_MENU,
                        createPayload(player, session)
                );
                return;
            }

            craftService.requireSession(player, payload.getSessionId()).setResponseRequestId(payload.getRequestId());
            switch (payload.getAction()) {
                case CONTINUE -> {
                    GiftCraftSession session = craftService.continueCraft(player, payload);
                    sendUpdate(player, session);
                }

                case COMPLETE_WRAPPING_STEP -> {
                    GiftCraftSession session = craftService.completeWrappingStep(
                            player, payload
                    );

                    sendUpdate(player, session);
                }

                case FINISH -> finish(player, payload.getSessionId());

                case CANCEL -> {
                    craftService.requireSession(player, payload.getSessionId());
                    craftService.cancel(player);
                }
            }
        } catch (IllegalArgumentException | IllegalStateException exception) {
            sendError(player, exception.getMessage());

            GiftCraftSession session = craftService.getSession(player);

            if (session != null) {
                sendUpdate(player, session);
            }
        }
    }

    private void finish(NewYearPlayer player, UUID sessionId) {
        Gift gift = craftService.finish(player, sessionId);

        messageService.send(
                player.getPlayer(),
                NewYearChannel.GIFT_CRAFT_FINISHED,
                new GiftCraftFinishedPayload(sessionId, gift)
        );
    }

    private void sendUpdate(NewYearPlayer player, GiftCraftSession session) {
        messageService.send(
                player.getPlayer(),
                NewYearChannel.UPDATE_GIFT_CRAFT_MENU,
                createPayload(player, session)
        );
    }

    private void sendError(NewYearPlayer player, String message) {
        if (message == null || message.isBlank()) {
            message = NewYearI18n.COMMON_ACTION_FAILED;
        }

        menuService.showError(player, message);
    }

    private void handleItemsRequest(Player bukkitPlayer, GiftCraftItemsPayload request) {
        NewYearPlayer player = bukkitPlayer.getBungeePlayer();

        if (player == null || request == null || request.getCategory() == null) {
            return;
        }

        GiftCraftItemsPayload response = new GiftCraftItemsPayload();
        response.setSessionId(request.getSessionId());
        response.setRequestId(request.getRequestId());
        response.setCategory(request.getCategory());
        response.setOffset(request.getOffset());

        GiftCraftSession session = craftService.getSession(player);
        boolean active = session != null
                && session.getId().equals(request.getSessionId())
                && session.getStage() == GiftCraftStage.COMPONENTS;

        switch (request.getCategory()) {
            case PAPER -> {
                List<WrappingPaper> papers = active
                        ? craftService.getAvailablePapers(player, session, request.getRarity())
                        : List.of();
                response.setTotalCount(papers.size());
                response.setPapers(new ArrayList<>(LazyLoadingUtils.getBatch(papers, PAGE_SIZE, request.getOffset())));
            }
            case TOY -> {
                List<Toy> toys = active
                        ? craftService.getAvailableToys(player, session, request.getRarity())
                        : List.of();
                response.setTotalCount(toys.size());
                response.setToys(new ArrayList<>(LazyLoadingUtils.getBatch(toys, PAGE_SIZE, request.getOffset())));
            }
        }

        messageService.send(player.getPlayer(), NewYearChannel.GIFT_CRAFT_ITEMS, response);
    }

    private GiftCraftMenuPayload createPayload(NewYearPlayer player, GiftCraftSession session) {
        GiftCraftConfig config = craftConfig.get();

        GiftCraftMenuPayload payload = new GiftCraftMenuPayload();
        payload.setSessionId(session.getId());
        payload.setRequestId(session.getResponseRequestId());
        payload.setStationLevel(session.getStationLevel());
        payload.setStage(session.getStage());
        payload.setSelectedPaper(session.getReservedPaper());
        payload.setSelectedToy(session.getReservedToy());
        payload.setSelectedWrapping(session.getWrapping());
        payload.setCompletedWrappingSteps(session.getCompletedWrappingSteps());
        payload.setAssemblyPage(session.getAssemblyPage());
        payload.setPageComplete(craftService.isPageComplete(session));
        payload.setAssetBaseUrl(config.getAssetBaseUrl());
        payload.setAssembly(session.getSettings());
        payload.setStampElapsedMillis(Math.max(0, System.currentTimeMillis() - session.getPageStartedAtMillis()));
        payload.setFeedback(session.getFeedback());
        if (session.getStage() == GiftCraftStage.COMPONENTS) {
            payload.setOrders(sleighService.pendingOrders(player));
        }
        return payload;
    }
}
