package dev.jhonnik.newyear.gift.craft.menu;

import dev.jhonnik.newyear.NewYearChannel;
import dev.jhonnik.newyear.gift.Gift;
import dev.jhonnik.newyear.gift.craft.GiftCraftActionPayload;
import dev.jhonnik.newyear.gift.craft.GiftCraftFinishedPayload;
import dev.jhonnik.newyear.gift.craft.GiftCraftMenuPayload;
import dev.jhonnik.newyear.gift.craft.GiftCraftService;
import dev.jhonnik.newyear.gift.craft.GiftCraftSession;
import dev.jhonnik.newyear.gift.craft.GiftCraftStage;
import dev.jhonnik.newyear.gift.craft.config.GiftCraftConfig;
import dev.jhonnik.newyear.gift.storage.GiftStorageService;
import dev.jhonnik.newyear.player.NewYearPlayer;
import dev.jhonnik.newyear.toy.Toy;
import dev.jhonnik.newyear.wrappingpaper.WrappingPaper;
import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.menu.payload.ShowMenuErrorPayload;
import dev.matswuuu.simulator.notification.NotificationService;
import dev.matswuuu.simulator.number.BigNumber;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.UUID;

public class GiftCraftMenu {

    private final GiftCraftService craftService;
    private final GiftStorageService giftStorageService;
    private final MessageService messageService;
    private final ConfigSupplier<GiftCraftConfig> craftConfig;

    public GiftCraftMenu(
            GiftCraftService craftService,
            GiftStorageService giftStorageService,
            MessageService messageService,
            ConfigSupplier<GiftCraftConfig> craftConfig
    ) {
        this.craftService = craftService;
        this.giftStorageService = giftStorageService;
        this.messageService = messageService;
        this.craftConfig = craftConfig;

        messageService.registerListener(
                NewYearChannel.GIFT_CRAFT_ACTION,
                GiftCraftActionPayload.class,
                this::handleAction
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
            craftService.requireSession(player, payload.getSessionId()).setResponseRequestId(payload.getRequestId());
            switch (payload.getAction()) {
                case SELECT_PAPER -> {
                    GiftCraftSession session = craftService.selectPaper(
                            player,
                            payload.getSessionId(),
                            payload.getPaperName()
                    );

                    sendUpdate(player, session);
                }

                case SELECT_TOY -> {
                    GiftCraftSession session = craftService.selectToy(
                            player,
                            payload.getSessionId(),
                            payload.getToyId()
                    );

                    sendUpdate(player, session);
                }

                case SELECT_WRAPPING -> sendUpdate(player, craftService.selectWrapping(
                        player, payload.getSessionId(), payload.getWrapping()
                ));

                case CONTINUE -> {
                    GiftCraftSession session = craftService.continueCraft(
                            player,
                            payload.getSessionId()
                    );
                    sendUpdate(player, session);
                }

                case COMPLETE_WRAPPING_STEP -> {
                    GiftCraftSession session = craftService.completeWrappingStep(
                            player, payload
                    );

                    sendUpdate(player, session);
                }

                case FINISH -> finish(player, payload.getSessionId());

                case BACK -> {
                    GiftCraftSession session = craftService.goBack(
                            player,
                            payload.getSessionId()
                    );

                    sendUpdate(player, session);
                }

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
                new GiftCraftFinishedPayload(
                        sessionId,
                        gift,
                        giftStorageService.getFreeSlots(player)
                )
        );

        String stats = String.join("\n", gift.getReceiveDescription());
        String coloredName = gift.getDisplayNameColor() + gift.getDisplayName() + "§r";
        NotificationService.success(
                player,
                "§aПодарок создан: %s\n§7%s",
                coloredName,
                stats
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
            message = "Не удалось выполнить действие";
        }

        messageService.send(
                player.getPlayer(),
                "sim:menu-error",
                new ShowMenuErrorPayload(message)
        );
    }

    private GiftCraftMenuPayload createPayload(NewYearPlayer player, GiftCraftSession session) {
        List<WrappingPaper> papers = getAvailablePapers(player, session);
        List<Toy> toys = getAvailableToys(player, session);
        GiftCraftConfig config = craftConfig.get();

        GiftCraftMenuPayload payload = new GiftCraftMenuPayload();
        payload.setSessionId(session.getId());
        payload.setRequestId(session.getResponseRequestId());
        payload.setStationLevel(session.getStationLevel());
        payload.setStage(session.getStage());
        payload.setAvailablePapers(papers);
        payload.setAvailableToys(toys);
        payload.setSelectedPaper(session.getReservedPaper());
        payload.setSelectedToy(session.getReservedToy());
        payload.setSelectedWrapping(session.getWrapping());
        payload.setCompletedWrappingSteps(session.getCompletedWrappingSteps());
        payload.setAssemblyPage(session.getAssemblyPage());
        payload.setPageComplete(craftService.isPageComplete(session));
        payload.setStorageFreeSlots(giftStorageService.getFreeSlots(player));
        payload.setStorageCapacity(giftStorageService.getCapacity(player));
        payload.setAssetBaseUrl(config.getAssetBaseUrl());
        payload.setAssembly(session.getSettings());
        payload.setStampElapsedMillis(Math.max(0, System.currentTimeMillis() - session.getPageStartedAtMillis()));
        payload.setFeedback(session.getFeedback());
        return payload;
    }

    private List<WrappingPaper> getAvailablePapers(NewYearPlayer player, GiftCraftSession session) {
        if (session.getStage() != GiftCraftStage.COMPONENTS) {
            return List.of();
        }

        return player.getInventory()
                .getItems(WrappingPaper.class)
                .stream()
                .filter(paper -> paper.getLevel() == session.getStationLevel())
                .filter(paper -> paper.getQuantity() != null)
                .filter(paper -> paper.getQuantity().greaterThan(BigNumber.ZERO))
                .toList();
    }

    private List<Toy> getAvailableToys(NewYearPlayer player, GiftCraftSession session) {
        WrappingPaper selectedPaper = session.getReservedPaper();

        if (session.getStage() != GiftCraftStage.COMPONENTS || selectedPaper == null) {
            return List.of();
        }

        return player.getInventory()
                .getItems(Toy.class)
                .stream()
                .filter(toy -> toy.getLevel() == session.getStationLevel())
                .filter(toy -> toy.getRarity() == selectedPaper.getRarity())
                .toList();
    }
}
