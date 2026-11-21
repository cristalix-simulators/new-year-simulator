package dev.jhonnik.newyear.elf.menu;

import gg.cristalix.enginex.util.TextUtil;
import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.jhonnik.newyear.i18n.NewYearI18n;
import dev.jhonnik.newyear.elf.*;
import dev.jhonnik.newyear.tooltip.NewYearTooltips;
import dev.jhonnik.newyear.ui.NewYearMenuTheme;
import dev.matswuuu.message.MessageService;
import dev.matswuuu.message.PayloadListener;
import dev.matswuuu.simulator.SimulatorTexture;
import dev.matswuuu.simulator.donate.payload.RequestDonateProductPayload;
import dev.matswuuu.simulator.element.CompoundDisplay;
import dev.matswuuu.simulator.element.block.TitleElement;
import dev.matswuuu.simulator.element.donate.DonateModal;
import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.rare.Rarity;
import dev.matswuuu.simulator.util.NumberUtils;
import dev.xdark.clientapi.render.font.Font;
import dev.xdark.clientapi.resource.ResourceLocation;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.color.Color;
import gg.cristalix.enginex.color.palette.ButtonColor;
import gg.cristalix.enginex.color.palette.MinecraftColor;
import gg.cristalix.enginex.color.palette.Palette;
import gg.cristalix.enginex.element.Container;
import gg.cristalix.enginex.element.Image;
import gg.cristalix.enginex.element.Rectangle;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.button.Button;
import gg.cristalix.enginex.element.carved.CarvedRectangle;
import gg.cristalix.enginex.element.layout.type.HorizontalLayout;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;
import gg.cristalix.enginex.event.element.ButtonLeftActionEvent;
import gg.cristalix.enginex.event.tick.PreTickEvent;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;

import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeoutException;

public final class ElfMenu extends AbstractMenu {

    private static final double MAP_WIDTH = 820;
    private static final double PANEL_HEIGHT = 540;
    private static final double DETAILS_WIDTH = 360;
    private static final double GAP = 14;
    private static final double CONTENT_WIDTH = MAP_WIDTH + GAP + DETAILS_WIDTH;

    private static final double DETAILS_INSET = 14;
    private static final double DETAILS_CONTENT_WIDTH = DETAILS_WIDTH - DETAILS_INSET * 2;
    private static final double INNER_TEXT_WIDTH = DETAILS_CONTENT_WIDTH - 24;

    private static final V3 MAP_SIZE = new V3(MAP_WIDTH, PANEL_HEIGHT);
    private static final V3 DETAILS_SIZE = new V3(DETAILS_WIDTH, PANEL_HEIGHT);
    private static final V3 SLOT_SIZE = new V3(100, 100);
    private static final V3 ELF_HEAD_SIZE = new V3(40, 40);
    private static final V3 LOCATION_TAB_SIZE = new V3(270, 50);

    private static final double FOOTER_INSET = 12;
    private static final double FOOTER_HEIGHT = 58;
    private static final double DONATE_BUTTON_WIDTH = 128;
    private static final double DONATE_BUTTON_HEIGHT = 42;
    private static final double DONATE_BUTTON_GAP = 8;
    private static final double FOOTER_SECTION_GAP = 14;
    private static final Timer DONATE_REQUEST_TIMER = new Timer("elf-donate-requests", true);
    private final DonateModal donateModal = new DonateModal();
    private final HorizontalLayout locationTabs = new HorizontalLayout().setSpacing(8);
    private final Container mapLayer = new Container().setSize(MAP_SIZE);
    private final Container slotLayer = new Container().setSize(MAP_SIZE);
    private final Rectangle mapShade = new Rectangle()
            .setSize(MAP_SIZE)
            .setColor(Palette.BLACK_86.alpha(0.25));
    private final CarvedRectangle mapPanel = new CarvedRectangle()
            .setSize(MAP_SIZE)
            .setCarveSize(2)
            .setColor(NewYearMenuTheme.PANEL)
            .setOutlineColor(NewYearMenuTheme.BORDER)
            .addChild(mapLayer);
    private final Container detailsContent = new Container()
            .setSize(new V3(DETAILS_CONTENT_WIDTH, PANEL_HEIGHT - DETAILS_INSET * 2))
            .setPos(new V3(DETAILS_INSET, DETAILS_INSET));
    private final CarvedRectangle detailsPanel = new CarvedRectangle()
            .setSize(DETAILS_SIZE)
            .setCarveSize(2)
            .setColor(NewYearMenuTheme.PANEL)
            .setOutlineColor(NewYearMenuTheme.BORDER)
            .addChild(detailsContent);
    private final Text balanceText = new Text(NewYearI18n.ELF_ELF_MENU_SNOWFLAKES_ZERO);
    private final Text workingCountText = new Text(NewYearI18n.ELF_ELF_MENU_WORKING_ZERO)
            .setScale(0.85)
            .setColor(Palette.GREEN);
    private final Text energyDemandText = new Text(NewYearI18n.ELF_ELF_MENU_DEMAND_ZERO)
            .setScale(0.85)
            .setColor(NewYearMenuTheme.MUTED);
    private final Text energyText = new Text(NewYearI18n.ELF_ELF_MENU_ENERGY_ZERO)
            .setFont(Font.MINECRAFT_FIVE)
            .setColor(Palette.GREEN);
    private final Text energyStateText = new Text().setColor(NewYearMenuTheme.MUTED);
    private final Rectangle energyBarBackground = new Rectangle()
            .setSize(new V3(CONTENT_WIDTH - 24, 12))
            .setColor(NewYearMenuTheme.CARD);
    private final Rectangle energyBarProgress = new Rectangle()
            .setSize(new V3(0, 12))
            .setColor(Palette.GREEN);
    private final Text actionTimerText = new Text().setColor(Palette.GREEN);
    private final Container donateButtons = new Container()
            .setSize(new V3(0, DONATE_BUTTON_HEIGHT));
    private final Container footerHeader = new Container()
            .setSize(new V3(CONTENT_WIDTH - FOOTER_INSET * 2, 24))
            .setPos(new V3(FOOTER_INSET, 6));
    private final Container footerBar = new Container()
            .setSize(new V3(CONTENT_WIDTH - FOOTER_INSET * 2, 12))
            .setPos(new V3(FOOTER_INSET, 36));
    private final VerticalLayout content = new VerticalLayout().setSpacing(10);
    private final CarvedRectangle energyFooter = new CarvedRectangle()
            .setSize(new V3(CONTENT_WIDTH, FOOTER_HEIGHT))
            .setCarveSize(2)
            .setColor(NewYearMenuTheme.PANEL)
            .setOutlineColor(NewYearMenuTheme.BORDER);
    private int pendingDonateRequests;
    private Image mapBackground = new Image().setSize(MAP_SIZE);
    private double energyBarWidth = CONTENT_WIDTH - FOOTER_INSET * 2;
    private List<String> renderedDonateProducts = Collections.emptyList();
    private int donateRenderVersion;
    private ElfMenuPayload payload;
    private String selectedWorldId;
    private ElfSection selectedSection;
    private int selectedSlotIndex = -1;
    private ElfUpgradeType selectedUpgradeType;
    private DetailsTab detailsTab = DetailsTab.OVERVIEW;
    private String loadedBackgroundPath;
    private boolean requestPending;
    private boolean closeSent;

    private final Map<String, SlotCard> slotCards = new HashMap<>();

    private List<Object> renderedMapKey;
    private List<Object> renderedLocationsKey;
    private List<Object> renderedDetailsKey;

    private Text detailsStatusText;
    private Text detailsCargoText;

    public ElfMenu() {
        NewYearTooltips.text(
                actionTimerText,
                NewYearI18n.ELF_ELF_MENU_CURRENT_ACTION_HINT
        );

        NewYearTooltips.text(
                balanceText,
                NewYearI18n.ELF_ELF_MENU_SNOWFLAKES_TOOLTIP
        );
        NewYearTooltips.text(
                workingCountText,
                NewYearI18n.ELF_ELF_MENU_WORKING_TOOLTIP
        );
        NewYearTooltips.text(
                energyDemandText,
                NewYearI18n.ELF_ELF_MENU_DEMAND_TOOLTIP
        );
        NewYearTooltips.text(
                energyText,
                NewYearI18n.ELF_ELF_MENU_ENERGY_TOOLTIP
        );
        NewYearTooltips.text(
                energyStateText,
                NewYearI18n.ELF_ELF_MENU_REGENERATION_TOOLTIP
        );

        mapLayer.addChild(mapBackground, mapShade, slotLayer);

        HorizontalLayout body = new HorizontalLayout()
                .setSpacing(GAP)
                .addChild(mapPanel, detailsPanel);

        Container tabsArea = new Container()
                .setSize(new V3(MAP_WIDTH, 50))
                .addChild(locationTabs);

        CarvedRectangle workforceSummary = new CarvedRectangle()
                .setSize(new V3(DETAILS_WIDTH, 50))
                .setCarveSize(2)
                .setColor(NewYearMenuTheme.PANEL)
                .setOutlineColor(NewYearMenuTheme.BORDER)
                .addChild(
                        workingCountText.setPos(new V3(12, 6)),
                        energyDemandText.setPos(new V3(12, 27))
                );

        HorizontalLayout topRow = new HorizontalLayout()
                .setSpacing(GAP)
                .addChild(tabsArea, workforceSummary);

        footerHeader.addChild(
                energyText.setOriginAndAlign(Relative.LEFT),
                energyStateText
                        .setOriginAndAlign(Relative.RIGHT)
                        .setPos(new V3(-8, 0))
        );

        footerBar.addChild(energyBarBackground, energyBarProgress);

        energyFooter.addChild(footerHeader, footerBar, donateButtons);
        updateFooterLayout(0);

        content.addChild(topRow, body, energyFooter);

        getRootElement().addChild(content);

        setHeader(NewYearI18n.COMMON_ELF_MANAGEMENT);
        balanceText.setPos(new V3(-14, 0)).setOriginAndAlign(Relative.RIGHT);
        header.getBackgroundCarved().addChild(balanceText);

        mapPanel.registerEvent(PreTickEvent.class, event -> updateActionTimer());

        addModal(donateModal);
        donateModal.setOnEscapeClose(donateModal::close);

        renderEmptyDetails();
    }

    @Override
    public void close() {
        if (!closeSent) {
            closeSent = true;
            MessageService.get().sendJson(
                    ElfMenuActionPayload.CHANNEL,
                    ElfMenuActionPayload.close()
            );
        }

        donateRenderVersion++;
        renderedDonateProducts = Collections.emptyList();
        donateButtons.clearChildren();

        payload = null;
        updateFooterLayout(0);
        requestPending = false;
        pendingDonateRequests = 0;

        renderedMapKey = null;
        renderedLocationsKey = null;
        renderedDetailsKey = null;

        slotCards.clear();
        slotLayer.clearChildren();
        locationTabs.clearChildren();

        detailsStatusText = null;
        detailsCargoText = null;

        super.close();
    }

    public void setPayload(ElfMenuPayload payload) {
        if (payload == null) {
            return;
        }

        this.payload = payload;

        if (payload.isOpenMenu()
                && payload.getSelectedWorldId() != null
                && payload.getSelectedSection() != null
                && payload.getSelectedSlotIndex() >= 0) {
            selectedWorldId = payload.getSelectedWorldId();
            selectedSection = payload.getSelectedSection();
            selectedSlotIndex = payload.getSelectedSlotIndex();
            selectedUpgradeType = null;
            detailsTab = DetailsTab.OVERVIEW;
        }

        closeSent = false;
        requestPending = false;

        loadBackground(payload.getBackgroundPath());
        normalizeSelection();
        render();
    }

    private void loadBackground(String path) {
        if (path == null || path.trim().isEmpty() || path.equals(loadedBackgroundPath)) {
            return;
        }

        ResourceLocation texture = SimulatorTexture.resolve(path);
        if (texture == null) {
            return;
        }

        Image loaded = SimulatorTexture.image(texture).setSize(MAP_SIZE);

        mapLayer.removeChild(mapBackground);
        mapLayer.removeChild(mapShade);
        mapLayer.removeChild(slotLayer);

        mapBackground = loaded;
        loadedBackgroundPath = path;

        mapLayer.addChild(mapBackground, mapShade, slotLayer);
    }

    private void normalizeSelection() {
        ElfLocationView location = findLocation(selectedWorldId);

        if (location == null || !location.isAvailable()) {
            location = locations().stream()
                    .filter(ElfLocationView::isAvailable)
                    .findFirst()
                    .orElse(locations().isEmpty() ? null : locations().get(0));

            selectedWorldId = location == null ? null : location.getWorldId();
            selectedSection = null;
            selectedSlotIndex = -1;
            selectedUpgradeType = null;
            detailsTab = DetailsTab.OVERVIEW;
        }

        if (selectedSection != null && findSlot(selectedSection, selectedSlotIndex) == null) {
            selectedSection = null;
            selectedSlotIndex = -1;
            selectedUpgradeType = null;
            detailsTab = DetailsTab.OVERVIEW;
        }
    }

    private void updateFooterLayout(int donateButtonCount) {
        double innerWidth = CONTENT_WIDTH - FOOTER_INSET * 2;

        double donateWidth = donateButtonCount == 0
                ? 0
                : donateButtonCount * DONATE_BUTTON_WIDTH + (donateButtonCount - 1) * DONATE_BUTTON_GAP;

        double sectionGap = donateButtonCount == 0 ? 0 : FOOTER_SECTION_GAP;

        energyBarWidth = innerWidth - donateWidth - sectionGap;

        footerHeader.setSize(new V3(energyBarWidth, 24));
        footerBar.setSize(new V3(energyBarWidth, 12));
        energyBarBackground.setSize(new V3(energyBarWidth, 12));

        donateButtons
                .setSize(new V3(donateWidth, DONATE_BUTTON_HEIGHT))
                .setPos(new V3(
                        CONTENT_WIDTH - FOOTER_INSET - donateWidth,
                        (FOOTER_HEIGHT - DONATE_BUTTON_HEIGHT) / 2.0
                ));

        updateEnergyBarProgress();
    }

    private void updateEnergyBarProgress() {
        double ratio = 0.0;

        if (payload != null) {
            double maximum = Math.max(1.0, payload.getMaximumEnergy());
            double energy = Math.max(0.0, Math.min(payload.getEnergy(), maximum));

            ratio = energy / maximum;
        }

        energyBarProgress.setSize(new V3(energyBarWidth * ratio, 12));
    }

    private CompletableFuture<RequestDonateProductPayload> requestDonateProduct(String productId) {
        MessageService service = MessageService.get();
        CompletableFuture<RequestDonateProductPayload> future = new CompletableFuture<>();

        PayloadListener<RequestDonateProductPayload> listener = new PayloadListener<RequestDonateProductPayload>() {
            @Override
            public Class<RequestDonateProductPayload> getPayloadType() {
                return RequestDonateProductPayload.class;
            }

            @Override
            public String getChannel() {
                return "sim:res-don-prod";
            }

            @Override
            public void onReceived(RequestDonateProductPayload response) {
                if (productId.equals(response.getProductId())
                        && response.getCount() == 1) {
                    future.complete(response);
                }
            }
        };

        TimerTask timeout = new TimerTask() {
            @Override
            public void run() {
                future.completeExceptionally(new TimeoutException("Elf donate request timed out: " + productId));
            }
        };

        service.registerListener(listener);

        future.whenComplete((response, error) -> {
            timeout.cancel();
            service.unregisterListener(listener);
        });

        DONATE_REQUEST_TIMER.schedule(timeout, 10_000L);

        try {
            service.sendJson(
                    "sim:req-don-prod",
                    new RequestDonateProductPayload(productId, 1)
            );
        } catch (RuntimeException exception) {
            future.completeExceptionally(exception);
        }

        return future;
    }

    private void openDonatePurchase(String productId) {
        if (requestPending || pendingDonateRequests > 0) {
            return;
        }

        donateModal.load(productId, 1);
        donateModal.open();
    }

    private void renderDonateButtons() {
        List<String> available = payload.getAvailableDonateProducts();
        List<String> products = new ArrayList<>();

        if (available != null) {
            for (String id : available) {
                if ("offline-elf-income".equals(id) || "extra-energy".equals(id) || "fast-energy-recovery".equals(id)) {
                    products.add(id);
                }
            }
        }

        if (products.equals(renderedDonateProducts)) {
            return;
        }

        renderedDonateProducts = new ArrayList<>(products);
        int version = ++donateRenderVersion;

        donateButtons.clearChildren();

        pendingDonateRequests = products.size();
        updateFooterLayout(products.size());

        if (products.isEmpty()) {
            return;
        }

        pendingDonateRequests = products.size();
        for (int index = 0; index < products.size(); index++) {
            String productId = products.get(index);

            Button button = new Button()
                    .setSize(new V3(DONATE_BUTTON_WIDTH, DONATE_BUTTON_HEIGHT))
                    .setPos(new V3(index * (DONATE_BUTTON_WIDTH + DONATE_BUTTON_GAP), 0))
                    .setCarveSize(2)
                    .setButtonColorInstant(NewYearMenuTheme.PRIMARY)
                    .setActive(false);

            NewYearTooltips.text(
                    button,
                    () -> TextUtil.getLocalizedText(donateButtonName(productId))
                            + "\n§7" + TextUtil.getLocalizedText(donateButtonDescription(productId))
            );

            CompoundDisplay icon = new CompoundDisplay()
                    .setSize(new V3(32, 32))
                    .setPos(new V3(
                            8,
                            (DONATE_BUTTON_HEIGHT - 28) / 2.0
                    ));

            Text price = new Text(NewYearI18n.COMMON_LOADING)
                    .setScale(0.9)
                    .setOriginAndAlign(Relative.LEFT)
                    .setPos(new V3(44, 0));

            button.addChild(icon, price);

            button.registerEvent(
                    ButtonLeftActionEvent.class,
                    event -> openDonatePurchase(productId)
            );

            donateButtons.addChild(button);

            requestDonateProduct(productId)
                    .whenComplete((response, error) ->
                            Enginex.getMinecraft().execute(() -> {
                                if (payload == null || version != donateRenderVersion) {
                                    return;
                                }

                                pendingDonateRequests--;

                                if (error != null || response == null) {
                                    price.setValue("i18n.simulator.common.unavailable");
                } else {
                                    if (response.getDisplay() != null) {
                                        icon.apply(response.getDisplay());
                                    }

                                    price.setValue(NumberUtils.formatPrice(
                                            response.getPrice(),
                                            response.getDiscount()
                                    ));

                                    button.setActive(true);
                                }
            })
                    );
        }
    }

    private String donateButtonName(String productId) {
        switch (productId) {
            case "offline-elf-income":
                return NewYearI18n.ELF_ELF_MENU_OFFLINE_WORK;
            case "extra-energy":
                return NewYearI18n.ELF_ELF_MENU_EXTRA_ENERGY;
            case "fast-energy-recovery":
                return NewYearI18n.ELF_ELF_MENU_FAST_REGENERATION;
            default:
                throw new IllegalArgumentException(
                        "Unknown elf donate product: " + productId
                );
        }
    }

    private String donateButtonDescription(String productId) {
        switch (productId) {
            case "offline-elf-income":
                return NewYearI18n.ELF_ELF_MENU_OFFLINE_WORK_DESCRIPTION;
            case "extra-energy":
                return NewYearI18n.ELF_ELF_MENU_EXTRA_ENERGY_DESCRIPTION;
            case "fast-energy-recovery":
                return NewYearI18n.ELF_ELF_MENU_FAST_REGENERATION_DESCRIPTION;
            default:
                throw new IllegalArgumentException(
                        "Unknown elf donate product: " + productId
                );
        }
    }

    private void render() {
        renderHeader();
        renderLocations();
        renderMap();
        renderDetails();
        renderDonateButtons();
    }

    private void renderHeader() {
        balanceText.setValue("\uE3C5 " + formatted(payload.getCurrencyBalance()));

        double maximum = Math.max(1, payload.getMaximumEnergy());
        double energy = Math.max(0, Math.min(payload.getEnergy(), maximum));

        energyText.setValue(SimulatorI18n.of(NewYearI18n.ELF_ELF_MENU_ENERGY, formatNumber(energy), formatNumber(maximum)));
        updateEnergyBarProgress();

        if (payload.isEnergyLocked()) {
            energyBarProgress.setColor(Palette.RED);
            energyStateText
                    .setValue(SimulatorI18n.of(NewYearI18n.ELF_ELF_MENU_RESUME_THRESHOLD, formatNumber(payload.getRestartThreshold())))
                    .setColor(Palette.RED);
        } else {
            energyBarProgress.setColor(Palette.GREEN);
            energyStateText
                    .setValue(SimulatorI18n.of(NewYearI18n.ELF_ELF_MENU_REGENERATION_PER_MINUTE, formatNumber(payload.getRegenerationPerMinute())))
                    .setColor(NewYearMenuTheme.MUTED);
        }

        int workingCount = 0;
        double energyDemandPerMinute = 0;

        for (ElfLocationView location : locations()) {
            if (!location.isAvailable()) {
                continue;
            }

            for (ElfSectionView section : sections(location)) {
                for (ElfSlotView slot : slots(section)) {
                    if (!slot.isOccupied()
                            || !slot.isAvailable()
                            || slot.isPaused()
                            || slot.getStatus() == ElfStatus.UNAVAILABLE
                            || slot.getStatus() == ElfStatus.WAITING_FOR_ENERGY
                            || slot.getStatus() == ElfStatus.WAITING_FOR_MATERIALS
                            || slot.getStatus() == ElfStatus.INVENTORY_FULL) {
                        continue;
                    }

                    workingCount++;

                    if (slot.getCycleDurationMillis() > 0) {
                        double amount = section.getSection() == ElfSection.GIFTS ? slot.getEfficiency() : 1;
                        energyDemandPerMinute += slot.getEnergyPerCycle() * amount * 60_000.0 / slot.getCycleDurationMillis();
                    }
                }
            }
        }

        workingCountText.setValue(SimulatorI18n.of(NewYearI18n.ELF_ELF_MENU_WORKING, workingCount));
        energyDemandText.setValue(SimulatorI18n.of(NewYearI18n.ELF_ELF_MENU_DEMAND, formatNumber(energyDemandPerMinute)));
    }

    private void renderLocations() {
        List<Object> nextKey = new ArrayList<>();

        for (ElfLocationView location : locations()) {
            nextKey.add(Arrays.<Object>asList(
                    location.getWorldId(),
                    location.getDisplayName(),
                    location.isAvailable(),
                    Objects.equals(selectedWorldId, location.getWorldId())
            ));
        }

        if (Objects.equals(renderedLocationsKey, nextKey)) {
            return;
        }

        renderedLocationsKey = nextKey;

        locationTabs.clearChildren();

        if (locations().isEmpty()) {
            locationTabs.addChild(new Text(NewYearI18n.ELF_ELF_MENU_NO_LOCATIONS).setColor(Palette.RED));
            return;
        }

        for (ElfLocationView location : locations()) {
            boolean selected = Objects.equals(selectedWorldId, location.getWorldId());

            Button button = new Button(location.getDisplayName())
                    .setSize(LOCATION_TAB_SIZE)
                    .setButtonColorInstant(selected ? NewYearMenuTheme.PRIMARY : NewYearMenuTheme.NEUTRAL);

            button.getTextElement().setFont(Font.MINECRAFT_FIVE);

            NewYearTooltips.text(
                    button,
                    SimulatorI18n.of(NewYearI18n.ELF_LOCATION_HINT, location.getDisplayName(),
                            location.isAvailable()
                                    ? NewYearI18n.ELF_ELF_MENU_LOCATION_TAB_OPEN_HINT
                                    : NewYearI18n.ELF_ELF_MENU_LOCATION_TAB_LOCKED_HINT)
            );

            if (!location.isAvailable()) {
                button.setActiveInstant(false);
            } else {
                button.registerEvent(ButtonLeftActionEvent.class, event -> selectLocation(location));
            }

            locationTabs.addChild(button);
        }
    }

    private void selectLocation(ElfLocationView location) {
        if (requestPending
                || location == null
                || !location.isAvailable()
                || Objects.equals(selectedWorldId, location.getWorldId())) {
            return;
        }

        selectedWorldId = location.getWorldId();
        selectedSection = null;
        selectedSlotIndex = -1;
        selectedUpgradeType = null;
        detailsTab = DetailsTab.OVERVIEW;
        render();
    }

    private void renderMap() {
        ElfLocationView location = findLocation(selectedWorldId);

        List<Object> nextKey = new ArrayList<>();
        nextKey.add(selectedWorldId);
        nextKey.add(location != null && location.isAvailable());

        for (ElfSectionView section : sections(location)) {
            nextKey.add(Arrays.<Object>asList(
                    section.getSection(),
                    section.getDisplayName(),
                    section.getResourceLevel()
            ));

            List<ElfSlotView> ordered = new ArrayList<>(slots(section));
            ordered.sort(Comparator.comparingInt(ElfSlotView::getIndex));

            for (ElfSlotView slot : ordered) {
                nextKey.add(Arrays.<Object>asList(
                        section.getSection(),
                        slot.getIndex()
                ));
            }
        }

        boolean rebuild = !Objects.equals(renderedMapKey, nextKey);

        if (rebuild) {
            slotLayer.clearChildren();
            slotCards.clear();

            if (location == null || !location.isAvailable()) {
                slotLayer.addChild(
                        new Text(NewYearI18n.ELF_ELF_MENU_LOCATION_UNAVAILABLE)
                                .setScale(1.25)
                                .setColor(Palette.RED)
                                .setOriginAndAlign(Relative.CENTER)
                );
            } else {
                int zoneNumber = 1;

                for (ElfSectionView section : sections(location)) {
                    double titleX = 12 + (zoneNumber - 1) * (MAP_WIDTH / sections(location).size());

                    slotLayer.addChild(zoneLabel(section, zoneNumber++, titleX));

                    List<ElfSlotView> ordered = new ArrayList<>(slots(section));

                    ordered.sort(Comparator.comparingInt(ElfSlotView::getIndex));

                    for (ElfSlotView slot : ordered) {
                        SlotCard card = new SlotCard();

                        slotCards.put(slotKey(section.getSection(), slot.getIndex()), card);

                        card.update(section, slot);
                        slotLayer.addChild(card.button);
                    }
                }
            }

            renderedMapKey = nextKey;
            return;
        }

        for (ElfSectionView section : sections(location)) {
            for (ElfSlotView slot : slots(section)) {
                SlotCard card = slotCards.get(slotKey(section.getSection(), slot.getIndex()));

                if (card != null) {
                    card.update(section, slot);
                }
            }
        }
    }

    private String slotKey(ElfSection section, int index) {
        return section.name() + ":" + index;
    }

    private CarvedRectangle zoneLabel(ElfSectionView section, int number, double x) {
        String heading = TextUtil.getLocalizedText(section.getDisplayName()).toUpperCase(java.util.Locale.ROOT);
        String resource = sectionResource(section.getSection());

        VerticalLayout text = new VerticalLayout()
                .setSpacing(3)
                .setPos(new V3(12, 7))
                .addChild(
                        fitText(heading, 1, 228, 17)
                                .setFont(Font.MINECRAFT_FIVE)
                                .setColor(NewYearMenuTheme.TITLE),
                        fitText(SimulatorI18n.of(NewYearI18n.ELF_ELF_MENU_LOCATION_LEVEL, resource, section.getResourceLevel()), 0.8, 228, 15)
                                .setColor(NewYearMenuTheme.MUTED)
                );

        return new CarvedRectangle()
                .setSize(new V3(252, 70))
                .setPos(new V3(x, 20))
                .setCarveSize(2)
                .setColor(NewYearMenuTheme.CARD)
                .setOutlineColor(NewYearMenuTheme.BORDER)
                .addChild(text);
    }

    private void renderDetails() {
        ElfSectionView section = findSection(selectedSection);
        ElfSlotView slot = findSlot(selectedSection, selectedSlotIndex);

        if (slot != null && detailsTab == DetailsTab.UPGRADES) {
            if (selectedUpgradeType == null || findUpgrade(slot, selectedUpgradeType) == null) {
                selectedUpgradeType = firstUpgradeType(slot);
            }
        }

        List<Object> nextKey = detailsKey(section, slot);

        if (Objects.equals(renderedDetailsKey, nextKey)) {
            updateDetailsValues();
            return;
        }

        detailsContent.clearChildren();
        detailsStatusText = null;
        detailsCargoText = null;

        if (section == null || slot == null) {
            renderEmptyDetails();
        } else {
            detailsContent.addChild(
                    sectionTitle(
                            SimulatorI18n.of(NewYearI18n.ELF_ELF_MENU_SECTION_SLOT, section.getDisplayName(), (slot.getIndex()+1)),
                            0
                    )
            );

            if (!slot.isAvailable()) {
                renderLockedSlot(section, slot);
            } else if (!slot.isOccupied()) {
                renderFreeSlot(section, slot);
            } else {
                renderElf(section, slot);
            }
        }

        renderedDetailsKey = nextKey;
        updateDetailsValues();
    }

    private List<Object> detailsKey(ElfSectionView section, ElfSlotView slot) {
        List<Object> key = new ArrayList<>();

        key.add(selectedWorldId);
        key.add(selectedSection);
        key.add(selectedSlotIndex);
        key.add(detailsTab);
        key.add(selectedUpgradeType);

        if (section == null || slot == null) {
            return key;
        }

        key.addAll(Arrays.<Object>asList(
                section.getDisplayName(),
                section.getElfDisplayName(),
                section.getElfDescription(),
                section.getResourceLevel(),

                slot.getType(),
                slot.isPurchased(),
                slot.isAvailable(),
                slot.isOccupied(),
                slot.getElfId(),
                slot.isPaused(),
                slot.getGiftSettings(),

                slot.getSlotPurchaseCost() == null ? null : slot.getSlotPurchaseCost().getFormatted(),

                slot.getElfPurchaseCost() == null ? null : slot.getElfPurchaseCost().getFormatted(),

                slot.getEfficiency(),
                slot.getCapacity(),
                slot.getEnergyPerCycle(),
                slot.getCycleDurationMillis(),
                slot.getDeliveryDurationMillis()
        ));

        if (slot.getUpgrades() != null) {
            for (ElfUpgradeView upgrade : slot.getUpgrades()) {
                key.add(Arrays.<Object>asList(
                        upgrade.getType(),
                        upgrade.getDisplayName(),
                        upgrade.getDescription(),
                        upgrade.getCurrentLevel(),
                        upgrade.getMaximumLevel(),
                        upgrade.getCurrentValue(),
                        upgrade.getNextValue(),
                        upgrade.getNextCost() == null ? null : upgrade.getNextCost().getFormatted()
                ));
            }
        }

        return key;
    }

    private void updateDetailsValues() {
        ElfSlotView slot = findSlot(selectedSection, selectedSlotIndex);

        if (slot == null) {
            return;
        }

        if (detailsStatusText != null) {
            ElfStatus status = slot.isPaused() ? ElfStatus.PAUSED : slot.getStatus();

            setTextIfChanged(
                    detailsStatusText,
                    SimulatorI18n.of(NewYearI18n.ELF_ELF_MENU_STATUS, statusColor(status), statusName(status))
            );
        }

        if (detailsCargoText != null) {
            setTextIfChanged(
                    detailsCargoText,
                    cargoText(findSection(selectedSection), slot)
            );
        }

        updateActionTimer();
    }

    private void renderEmptyDetails() {
        detailsContent.clearChildren();
        detailsContent.addChild(
                sectionTitle(NewYearI18n.ELF_ELF_MENU_WORKPLACE, 0),
                simplePreview(NewYearI18n.ELF_ELF_MENU_SELECT_SLOT, NewYearI18n.ELF_ELF_MENU_SELECT_SLOT_HINT)
        );
    }

    private void renderLockedSlot(ElfSectionView section, ElfSlotView slot) {
        detailsContent.addChild(
                simplePreview(
                        slot.getType() == ElfSlotType.DONATE ? NewYearI18n.ELF_ELF_MENU_EXTRA_SLOT : NewYearI18n.ELF_ELF_MENU_SLOT_LOCKED,
                        section.getElfDisplayName()
                )
        );

        if (slot.getType() == ElfSlotType.DONATE) {
            detailsContent.addChild(
                    fitText(
                            NewYearI18n.ELF_ELF_MENU_EXTRA_SLOT_HINT,
                            1, DETAILS_CONTENT_WIDTH, 18
                    )
                            .setColor(NewYearMenuTheme.MUTED)
                            .setPos(new V3(0, 170))
            );

            Button purchase = fullButton(NewYearI18n.ELF_ELF_MENU_BUY_EXTRA_SLOTS, NewYearMenuTheme.PRIMARY, 36);

            NewYearTooltips.text(
                    purchase,
                    NewYearI18n.ELF_ELF_MENU_EXTRA_SLOTS_TOOLTIP
            );

            purchase.setPos(new V3(0, PANEL_HEIGHT - DETAILS_INSET * 2 - 36));
            purchase.registerEvent(
                    ButtonLeftActionEvent.class,
                    event -> openDonatePurchase("extra-elf-slot")
            );

            detailsContent.addChild(purchase);
            return;
        }

        BigNumber cost = slot.getSlotPurchaseCost();

        if (cost == null) {
            detailsContent.addChild(
                    fitText(NewYearI18n.ELF_ELF_MENU_OPEN_PREVIOUS_FIRST, 1, DETAILS_CONTENT_WIDTH, 18)
                            .setColor(NewYearMenuTheme.MUTED)
                            .setPos(new V3(0, 170))
            );
            return;
        }

        VerticalLayout explanation = new VerticalLayout()
                .setSpacing(18)
                .setPos(new V3(0, 170))
                .addChild(
                        fitText(NewYearI18n.ELF_ELF_MENU_HIRE_AFTER_OPEN_HINT, 1, DETAILS_CONTENT_WIDTH, 18)
                                .setColor(NewYearMenuTheme.MUTED)
                );

        Button purchase = fullButton(SimulatorI18n.of(NewYearI18n.ELF_ELF_MENU_OPEN_FOR, formatted(cost)), NewYearMenuTheme.PRIMARY, 36);

        NewYearTooltips.text(
                purchase,
                SimulatorI18n.of(NewYearI18n.ELF_ELF_MENU_OPEN_SLOT_TOOLTIP, formatted(cost))
        );

        purchase.registerEvent(
                ButtonLeftActionEvent.class,
                event -> confirmPurchase(
                        ElfMenuAction.PURCHASE_SLOT,
                        section,
                        slot,
                        cost,
                        NewYearI18n.ELF_ELF_MENU_OPEN_SLOT
                )
        );

        explanation.addChild(purchase);
        detailsContent.addChild(explanation);
    }

    private void renderFreeSlot(ElfSectionView section, ElfSlotView slot) {
        detailsContent.addChild(
                simplePreview(NewYearI18n.ELF_ELF_MENU_FREE_SLOT, section.getElfDisplayName())
        );

        VerticalLayout information = new VerticalLayout()
                .setSpacing(12)
                .setPos(new V3(0, 160))
                .addChild(
                        sectionTitle(NewYearI18n.ELF_ELF_MENU_DESCRIPTION),
                        fitText(section.getElfDescription(), 1, DETAILS_CONTENT_WIDTH, 18)
                                .setColor(NewYearMenuTheme.MUTED)
                );

        BigNumber cost = slot.getElfPurchaseCost();

        if (cost != null) {
            Button hire = fullButton(SimulatorI18n.of(NewYearI18n.ELF_ELF_MENU_HIRE_FOR, formatted(cost)), NewYearMenuTheme.PRIMARY, 36);
            hire.registerEvent(
                    ButtonLeftActionEvent.class,
                    event -> confirmPurchase(ElfMenuAction.PURCHASE_ELF, section, slot, cost, NewYearI18n.ELF_ELF_MENU_HIRE_ELF)
            );
            information.addChild(hire);
        }

        detailsContent.addChild(information);
    }

    private void renderElf(ElfSectionView section, ElfSlotView slot) {
        ElfStatus displayStatus = slot.isPaused() ? ElfStatus.PAUSED : slot.getStatus();

        Text statusText = new Text(SimulatorI18n.of(NewYearI18n.ELF_ELF_MENU_STATUS, statusColor(displayStatus), statusName(displayStatus)))
                .setScale(0.9)
                .setLineHeight(18);

        detailsStatusText = statusText;

        VerticalLayout heroText = new VerticalLayout()
                .setSpacing(5)
                .setPos(new V3(12, 10))
                .addChild(
                        fitText(section.getElfDisplayName(), 1.16, INNER_TEXT_WIDTH, 20)
                                .setColor(NewYearMenuTheme.TITLE)
                                .setFont(Font.MINECRAFT_FIVE),
                        statusText,
                        fitText(
                                SimulatorI18n.of(NewYearI18n.ELF_ELF_MENU_ELF_LEVEL, sectionResource(section.getSection()), section.getResourceLevel()),
                                0.9, INNER_TEXT_WIDTH, 18
                        )
                );

        CarvedRectangle hero = new CarvedRectangle()
                .setSize(new V3(DETAILS_CONTENT_WIDTH, 114))
                .setPos(new V3(0, 28))
                .setCarveSize(2)
                .setColor(NewYearMenuTheme.CARD)
                .addChild(heroText);

        detailsContent.addChild(hero);
        renderDetailsTabs(slot);

        if (detailsTab == DetailsTab.OVERVIEW) {
            renderOverview(section, slot);
        } else if (detailsTab == DetailsTab.SETTINGS && section.getSection() == ElfSection.GIFTS) {
            renderGiftSettings(section, slot);
        } else {
            renderUpgrades(section, slot);
        }

        renderPauseButton(section, slot);
    }

    private void renderDetailsTabs(ElfSlotView slot) {
        boolean giftWorker = selectedSection == ElfSection.GIFTS;
        double width = giftWorker ? (DETAILS_CONTENT_WIDTH - 16) / 3 : (DETAILS_CONTENT_WIDTH - 8) / 2;

        Button overview = new Button(NewYearI18n.ELF_ELF_MENU_OVERVIEW)
                .setSize(new V3(width, 34))
                .setPos(new V3(0, 150))
                .setButtonColorInstant(detailsTab == DetailsTab.OVERVIEW ? NewYearMenuTheme.PRIMARY : NewYearMenuTheme.NEUTRAL);

        Button upgrades = new Button(NewYearI18n.COMMON_UPGRADES)
                .setSize(new V3(width, 34))
                .setPos(new V3(width + 8, 150))
                .setButtonColorInstant(detailsTab == DetailsTab.UPGRADES ? NewYearMenuTheme.PRIMARY : NewYearMenuTheme.NEUTRAL);

        overview.registerEvent(ButtonLeftActionEvent.class, event -> {
            detailsTab = DetailsTab.OVERVIEW;
            renderDetails();
        });

        upgrades.registerEvent(ButtonLeftActionEvent.class, event -> {
            detailsTab = DetailsTab.UPGRADES;
            if (selectedUpgradeType == null || findUpgrade(slot, selectedUpgradeType) == null) {
                selectedUpgradeType = firstUpgradeType(slot);
            }
            renderDetails();
        });

        detailsContent.addChild(overview, upgrades);
        if (giftWorker) {
            Button settings = new Button("i18n.simulator.settings.title")
                    .setSize(new V3(width, 34))
                    .setPos(new V3((width + 8) * 2, 150))
                    .setButtonColorInstant(detailsTab == DetailsTab.SETTINGS ? NewYearMenuTheme.PRIMARY : NewYearMenuTheme.NEUTRAL);
            settings.registerEvent(ButtonLeftActionEvent.class, event -> {
                detailsTab = DetailsTab.SETTINGS;
                renderDetails();
            });
            detailsContent.addChild(settings);
        }
    }

    private void renderGiftSettings(ElfSectionView section, ElfSlotView slot) {
        ElfGiftSettings settings = slot.getGiftSettings() == null
                ? new ElfGiftSettings() : slot.getGiftSettings().copy();
        Container content = new Container()
                .setSize(new V3(DETAILS_CONTENT_WIDTH, 282))
                .setPos(new V3(0, 198));
        content.addChild(sectionTitle(NewYearI18n.ELF_ELF_MENU_TOY_SELECTION));

        Button rarityOrder = new Button(settings.isRareFirst() ? NewYearI18n.ELF_ELF_MENU_RARER_FIRST : NewYearI18n.ELF_ELF_MENU_COMMON_FIRST)
                .setSize(new V3(DETAILS_CONTENT_WIDTH, 32)).setPos(new V3(0, 26));
        rarityOrder.setTooltip(NewYearI18n.ELF_ELF_MENU_SORT_HINT);
        rarityOrder.registerEvent(ButtonLeftActionEvent.class, event -> {
            ElfGiftSettings next = settings.copy();
            next.setRareFirst(!next.isRareFirst());
            sendGiftSettings(section, slot, next);
        });

        Button bonusOrder = new Button(settings.isBestBonusFirst() ? NewYearI18n.ELF_ELF_MENU_HIGHER_BONUS_FIRST : NewYearI18n.ELF_ELF_MENU_LOWER_BONUS_FIRST)
                .setSize(new V3(DETAILS_CONTENT_WIDTH, 32)).setPos(new V3(0, 64));
        bonusOrder.setTooltip(NewYearI18n.ELF_ELF_MENU_BONUS_HINT);
        bonusOrder.registerEvent(ButtonLeftActionEvent.class, event -> {
            ElfGiftSettings next = settings.copy();
            next.setBestBonusFirst(!next.isBestBonusFirst());
            sendGiftSettings(section, slot, next);
        });
        content.addChild(rarityOrder, bonusOrder, sectionTitle(NewYearI18n.ELF_ELF_MENU_ALLOWED_RARITIES, 106));

        double width = (DETAILS_CONTENT_WIDTH - 8) / 2;
        Rarity[] rarities = Rarity.values();
        for (int index = 0; index < rarities.length; index++) {
            Rarity rarity = rarities[index];
            boolean allowed = settings.getAllowedRarities().contains(rarity);
            Button button = new Button(SimulatorI18n.of(NewYearI18n.COMMON_COLORED_NAME, allowed ? "✓ " : "✕ ", rarity.getDisplayName()))
                    .setSize(new V3(width, 30))
                    .setPos(new V3((index % 2) * (width + 8), 132 + (index / 2) * 36))
                    .setButtonColorInstant(allowed ? NewYearMenuTheme.PRIMARY : NewYearMenuTheme.NEUTRAL);
            button.getTextElement().setScale(0.85);
            button.registerEvent(ButtonLeftActionEvent.class, event -> {
                ElfGiftSettings next = settings.copy();
                if (!next.getAllowedRarities().remove(rarity)) {
                    next.getAllowedRarities().add(rarity);
                }
                sendGiftSettings(section, slot, next);
            });
            content.addChild(button);
        }
        content.addChild(fitText(NewYearI18n.ELF_ELF_MENU_RARITIES_HINT,
                0.8, DETAILS_CONTENT_WIDTH, 15).setPos(new V3(0, 244)).setColor(NewYearMenuTheme.MUTED));
        detailsContent.addChild(content);
    }

    private void sendGiftSettings(ElfSectionView section, ElfSlotView slot, ElfGiftSettings settings) {
        ElfMenuActionPayload action = createSlotAction(ElfMenuAction.SET_GIFT_SETTINGS, section, slot);
        action.setGiftSettings(settings);
        send(action);
    }

    private void renderOverview(ElfSectionView section, ElfSlotView slot) {
        if (section.getSection() == ElfSection.GIFTS) {
            detailsContent.addChild(new VerticalLayout()
                    .setSpacing(6)
                    .setPos(new V3(0, 198))
                    .addChild(
                            sectionTitle(NewYearI18n.ELF_ELF_MENU_GIFT_PACKING),
                            actionTimerText,
                            detailsCargoText = workMetric(cargoText(section, slot),
                                    NewYearI18n.ELF_ELF_MENU_CURRENT_CYCLE_HINT),
                            workMetric(SimulatorI18n.of(NewYearI18n.ELF_ELF_MENU_PER_CYCLE, formatNumber(slot.getEfficiency())),
                                    NewYearI18n.ELF_ELF_MENU_PER_CYCLE_HINT),
                            workMetric(SimulatorI18n.of(NewYearI18n.ELF_ELF_MENU_ENERGY_PER_GIFT, formatNumber(slot.getEnergyPerCycle())),
                                    NewYearI18n.ELF_ELF_MENU_ENERGY_PER_GIFT_HINT),
                            workMetric(SimulatorI18n.of(NewYearI18n.ELF_ELF_MENU_PACKING_TIME, formatDuration(slot.getCycleDurationMillis())),
                                    NewYearI18n.ELF_ELF_MENU_PACKING_TIME_HINT),
                            sectionTitle(NewYearI18n.ELF_ELF_MENU_DESCRIPTION),
                            fitText(section.getElfDescription(), 1, DETAILS_CONTENT_WIDTH, 17)
                                    .setColor(NewYearMenuTheme.MUTED)
                    ));
            return;
        }
        VerticalLayout information = new VerticalLayout()
                .setSpacing(6)
                .setPos(new V3(0, 198))
                .addChild(
                        sectionTitle(NewYearI18n.ELF_ELF_MENU_WORK),
                        actionTimerText,
                        detailsCargoText = workMetric(
                                cargoText(section, slot),
                                NewYearI18n.ELF_ELF_MENU_CARGO_HINT
                        ),
                        workMetric(
                                SimulatorI18n.of(NewYearI18n.ELF_ELF_MENU_PER_CYCLE, formatNumber(slot.getEfficiency())),
                                NewYearI18n.ELF_ELF_MENU_PER_CYCLE_RESOURCES_HINT
                        ),
                        workMetric(
                                SimulatorI18n.of(NewYearI18n.ELF_ELF_MENU_ENERGY_PER_CYCLE, formatNumber(slot.getEnergyPerCycle())),
                                NewYearI18n.ELF_ELF_MENU_ENERGY_PER_CYCLE_HINT
                        ),
                        workMetric(
                                SimulatorI18n.of(NewYearI18n.ELF_ELF_MENU_WORK_TIME, formatDuration(slot.getCycleDurationMillis())),
                                NewYearI18n.ELF_ELF_MENU_WORK_TIME_HINT
                        ),
                        workMetric(
                                SimulatorI18n.of(NewYearI18n.ELF_ELF_MENU_DELIVERY_TIME, formatDuration(slot.getDeliveryDurationMillis())),
                                NewYearI18n.ELF_ELF_MENU_DELIVERY_TIME_HINT
                        ),
                        sectionTitle(NewYearI18n.ELF_ELF_MENU_DESCRIPTION),
                        fitText(section.getElfDescription(), 1, DETAILS_CONTENT_WIDTH, 17)
                                .setColor(NewYearMenuTheme.MUTED)
                );

        detailsContent.addChild(information);
        updateActionTimer();
    }

    private void renderUpgrades(ElfSectionView section, ElfSlotView slot) {
        if (selectedUpgradeType == null || findUpgrade(slot, selectedUpgradeType) == null) {
            selectedUpgradeType = firstUpgradeType(slot);
        }

        VerticalLayout upgradeList = new VerticalLayout()
                .setSpacing(5)
                .setPos(new V3(0, 198));

        for (ElfUpgradeType type : ElfUpgradeType.values()) {
            ElfUpgradeView upgrade = findUpgrade(slot, type);
            if (upgrade != null) {
                upgradeList.addChild(createUpgradeRow(upgrade));
            }
        }

        detailsContent.addChild(upgradeList);

        ElfUpgradeView selected = findUpgrade(slot, selectedUpgradeType);
        if (selected == null) {
            return;
        }

        CarvedRectangle description = new CarvedRectangle()
                .setSize(new V3(DETAILS_CONTENT_WIDTH, 50))
                .setPos(new V3(0, 382))
                .setCarveSize(2)
                .setColor(NewYearMenuTheme.CARD)
                .addChild(
                        fitText(selected.getDescription(), 1, INNER_TEXT_WIDTH, 17)
                                .setColor(NewYearMenuTheme.MUTED)
                                .setPos(new V3(12, 8))
                );

        detailsContent.addChild(description);

        if (selected.getNextCost() == null) {
            Button maximum = fullButton(NewYearI18n.ELF_ELF_MENU_MAX_REACHED, NewYearMenuTheme.NEUTRAL, 32)
                    .setPos(new V3(0, 438));

            NewYearTooltips.text(
                    maximum,
                    NewYearI18n.ELF_ELF_MENU_MAX_LEVEL_TOOLTIP
            );

            maximum.setActiveInstant(false);
            detailsContent.addChild(maximum);
            return;
        }

        Button purchase = fullButton(SimulatorI18n.of(NewYearI18n.ELF_ELF_MENU_UPGRADE_FOR, formatted(selected.getNextCost())), NewYearMenuTheme.PRIMARY, 32)
                .setPos(new V3(0, 438));

        purchase.registerEvent(
                ButtonLeftActionEvent.class,
                event -> confirmUpgrade(section, slot, selected)
        );

        detailsContent.addChild(purchase);
    }

    private Button createUpgradeRow(ElfUpgradeView upgrade) {
        boolean selected = selectedUpgradeType == upgrade.getType();

        String current = TextUtil.getLocalizedText(formatUpgradeValue(upgrade.getType(), upgrade.getCurrentValue()));

        String value = upgrade.getNextValue() == null
                ? current
                : current + "  →  §a"
                        + TextUtil.getLocalizedText(formatUpgradeValue(upgrade.getType(), upgrade.getNextValue()));

        Text nameText = new Text(shortUpgradeName(upgrade.getType()))
                .setPos(new V3(12, 0))
                .setOriginAndAlign(Relative.LEFT);

        Text valueText = new Text(value)
                .setColor(upgrade.getNextValue() == null ? Palette.GREEN : NewYearMenuTheme.MUTED)
                .setPos(new V3(-12, 0))
                .setOriginAndAlign(Relative.RIGHT);

        Container rowContent = new Container()
                .setSize(new V3(DETAILS_CONTENT_WIDTH, 40))
                .addChild(nameText, valueText);

        Button row = new Button()
                .setSize(new V3(DETAILS_CONTENT_WIDTH, 40))
                .setButtonColorInstant(selected ? NewYearMenuTheme.PRIMARY : NewYearMenuTheme.SELECTABLE)
                .addChild(rowContent);

        NewYearTooltips.text(
                row,
                upgrade.getDescription() == null ? "" : upgrade.getDescription()
        );

        row.registerEvent(ButtonLeftActionEvent.class, event -> {
            selectedUpgradeType = upgrade.getType();
            renderDetails();
        });

        return row;
    }

    private void renderPauseButton(ElfSectionView section, ElfSlotView slot) {
        Button pause = fullButton(
                slot.isPaused() ? NewYearI18n.ELF_ELF_MENU_RESUME_WORK : NewYearI18n.ELF_ELF_MENU_PAUSE_WORK,
                slot.isPaused() ? NewYearMenuTheme.PRIMARY : ButtonColor.RED,
                30
        ).setPos(new V3(0, 478));

        pause.registerEvent(ButtonLeftActionEvent.class, event -> {
            ElfMenuActionPayload action = createSlotAction(ElfMenuAction.SET_PAUSED, section, slot);
            action.setPaused(!slot.isPaused());
            send(action);
        });

        detailsContent.addChild(pause);
    }

    private void confirmPurchase(
            ElfMenuAction actionType,
            ElfSectionView section,
            ElfSlotView slot,
            BigNumber shownCost,
            String heading
    ) {
        if (requestPending || shownCost == null) {
            return;
        }

        String worldId = selectedWorldId;
        ElfSection sectionType = section.getSection();
        int slotIndex = slot.getIndex();
        String costText = formatted(shownCost);

        String message;
        if (actionType == ElfMenuAction.PURCHASE_ELF) {
            message = SimulatorI18n.of(NewYearI18n.ELF_ELF_MENU_HIRE_CONFIRM, section.getElfDisplayName(), costText);
        } else {
            message = SimulatorI18n.of(NewYearI18n.ELF_ELF_MENU_OPEN_AND_HIRE_CONFIRM, heading, section.getElfDisplayName(), costText);
        }

        confirm(message, confirmed -> {
            if (!confirmed
                    || requestPending
                    || payload == null
                    || !Objects.equals(selectedWorldId, worldId)
                    || selectedSection != sectionType
                    || selectedSlotIndex != slotIndex) {
                return;
            }

            ElfSlotView current = findSlot(sectionType, slotIndex);
            if (current == null) {
                return;
            }

            BigNumber currentCost = actionType == ElfMenuAction.PURCHASE_SLOT
                    ? current.getSlotPurchaseCost()
                    : current.getElfPurchaseCost();

            if (currentCost == null || !costText.equals(formatted(currentCost))) {
                return;
            }

            sendSlotAction(actionType, section, current);
        });
    }

    private void confirmUpgrade(ElfSectionView section, ElfSlotView slot, ElfUpgradeView shownUpgrade) {
        if (requestPending || shownUpgrade.getNextCost() == null || shownUpgrade.getNextValue() == null) {
            return;
        }

        String worldId = selectedWorldId;
        ElfSection sectionType = section.getSection();
        int slotIndex = slot.getIndex();
        ElfUpgradeType type = shownUpgrade.getType();

        String message = SimulatorI18n.of(NewYearI18n.ELF_ELF_MENU_UPGRADE_CONFIRM, shownUpgrade.getDisplayName(), formatUpgradeValue(type,shownUpgrade.getCurrentValue()), formatUpgradeValue(type,shownUpgrade.getNextValue()), formatted(shownUpgrade.getNextCost()));

        confirm(message, confirmed -> {
            if (!confirmed
                    || requestPending
                    || payload == null
                    || !Objects.equals(selectedWorldId, worldId)
                    || selectedSection != sectionType
                    || selectedSlotIndex != slotIndex) {
                return;
            }

            ElfSlotView currentSlot = findSlot(sectionType, slotIndex);
            ElfUpgradeView currentUpgrade = currentSlot == null ? null : findUpgrade(currentSlot, type);

            if (currentUpgrade == null
                    || currentUpgrade.getNextCost() == null
                    || currentUpgrade.getCurrentLevel() != shownUpgrade.getCurrentLevel()) {
                return;
            }

            ElfMenuActionPayload action = new ElfMenuActionPayload();
            action.setAction(ElfMenuAction.UPGRADE);
            action.setWorldId(worldId);
            action.setSection(sectionType);
            action.setSlotIndex(slotIndex);
            action.setUpgradeType(type);
            send(action);
        });
    }

    private CarvedRectangle simplePreview(String heading, String description) {
        VerticalLayout text = new VerticalLayout()
                .setSpacing(10)
                .setPos(new V3(12, 14))
                .addChild(
                        fitText(heading, 1.15, INNER_TEXT_WIDTH, 21).setColor(NewYearMenuTheme.TITLE),
                        fitText(description, 1, INNER_TEXT_WIDTH, 18).setColor(NewYearMenuTheme.MUTED)
                );

        return new CarvedRectangle()
                .setSize(new V3(DETAILS_CONTENT_WIDTH, 112))
                .setPos(new V3(0, 28))
                .setCarveSize(2)
                .setColor(NewYearMenuTheme.CARD)
                .addChild(text);
    }

    private Text fitText(String value, double scale, double availableWidth, double lineHeight) {
        double wrapWidth = Math.max(1, Math.floor((availableWidth - 4) / (2 * scale)));

        return new Text(value == null ? "" : value)
                .setScale(scale)
                .setLineHeight(lineHeight)
                .setClientAutoSkip(wrapWidth);
    }

    private Text workMetric(String value, String description) {
        Text text = fitText(value, 1, DETAILS_CONTENT_WIDTH, 17);
        NewYearTooltips.text(text, description);
        return text;
    }

    private Button fullButton(String value, ButtonColor color, double height) {
        return new Button(value)
                .setSize(new V3(DETAILS_CONTENT_WIDTH, height))
                .setButtonColorInstant(color);
    }

    private TitleElement sectionTitle(String value) {
        return getTitleElement(value, DETAILS_CONTENT_WIDTH);
    }

    private TitleElement sectionTitle(String value, double y) {
        TitleElement title = sectionTitle(value);
        title.setPos(new V3(0, y));
        return title;
    }

    private void updateActionTimer() {
        ElfSlotView slot = findSlot(selectedSection, selectedSlotIndex);

        if (slot != null && slot.getStatus() == ElfStatus.INVENTORY_FULL) {
            actionTimerText.setValue(NewYearI18n.ELF_ELF_MENU_PROCESS_FREE_SPACE);
            return;
        }

        if (slot == null || !slot.isOccupied() || slot.getActionType() == null) {
            actionTimerText.setValue(NewYearI18n.ELF_ELF_MENU_PROCESS_WAITING);
            return;
        }

        if (slot.getActionType() == ElfActionType.TO_WORK) {
            actionTimerText.setValue(NewYearI18n.ELF_ELF_MENU_PROCESS_GOING);
            return;
        }

        if (slot.getActionType() == ElfActionType.TO_DELIVERY) {
            actionTimerText.setValue(NewYearI18n.ELF_ELF_MENU_PROCESS_DELIVERING);
            return;
        }

        long remaining = Math.max(0, slot.getActionFinishesAt() - System.currentTimeMillis());
        String action = slot.getActionType() == ElfActionType.DELIVERY ? NewYearI18n.COMMON_DELIVERY : NewYearI18n.ELF_ELF_MENU_WORK;

        actionTimerText.setValue(TextUtil.getLocalizedText(action) + ": §f" + formatClock(remaining));
    }

    private void sendSlotAction(ElfMenuAction actionType, ElfSectionView section, ElfSlotView slot) {
        send(createSlotAction(actionType, section, slot));
    }

    private ElfMenuActionPayload createSlotAction(
            ElfMenuAction actionType,
            ElfSectionView section,
            ElfSlotView slot
    ) {
        ElfMenuActionPayload action = new ElfMenuActionPayload();
        action.setAction(actionType);
        action.setWorldId(selectedWorldId);
        action.setSection(section.getSection());
        action.setSlotIndex(slot.getIndex());

        return action;
    }

    private void send(ElfMenuActionPayload action) {
        if (requestPending || action == null) {
            return;
        }

        requestPending = true;
        MessageService.get().sendJson(ElfMenuActionPayload.CHANNEL, action);
    }

    private List<ElfLocationView> locations() {
        if (payload == null || payload.getLocations() == null) {
            return Collections.emptyList();
        }

        return payload.getLocations();
    }

    private List<ElfSectionView> sections(ElfLocationView location) {
        if (location == null || location.getSections() == null) {
            return Collections.emptyList();
        }

        return location.getSections();
    }

    private List<ElfSlotView> slots(ElfSectionView section) {
        if (section == null || section.getSlots() == null) {
            return Collections.emptyList();
        }

        return section.getSlots();
    }

    private ElfLocationView findLocation(String worldId) {
        if (worldId == null) {
            return null;
        }

        for (ElfLocationView location : locations()) {
            if (worldId.equals(location.getWorldId())) {
                return location;
            }
        }

        return null;
    }

    private ElfSectionView findSection(ElfSection target) {
        if (target == null) {
            return null;
        }

        ElfLocationView location = findLocation(selectedWorldId);

        for (ElfSectionView section : sections(location)) {
            if (section.getSection() == target) {
                return section;
            }
        }

        return null;
    }

    private ElfSlotView findSlot(ElfSection section, int slotIndex) {
        if (section == null || slotIndex < 0) {
            return null;
        }

        for (ElfSlotView slot : slots(findSection(section))) {
            if (slot.getIndex() == slotIndex) {
                return slot;
            }
        }

        return null;
    }

    private ElfUpgradeView findUpgrade(ElfSlotView slot, ElfUpgradeType type) {
        if (slot == null || type == null || slot.getUpgrades() == null) {
            return null;
        }

        for (ElfUpgradeView upgrade : slot.getUpgrades()) {
            if (upgrade.getType() == type) {
                return upgrade;
            }
        }

        return null;
    }

    private ElfUpgradeType firstUpgradeType(ElfSlotView slot) {
        for (ElfUpgradeType type : ElfUpgradeType.values()) {
            if (findUpgrade(slot, type) != null) {
                return type;
            }
        }

        return null;
    }

    private String shortUpgradeName(ElfUpgradeType type) {
        if (type == null) {
            return NewYearI18n.ELF_ELF_MENU_UPGRADE;
        }

        switch (type) {
            case ENERGY_EFFICIENCY:
                return NewYearI18n.ELF_ELF_MENU_ENERGY_EFFICIENCY;
            case EFFICIENCY:
                return NewYearI18n.ELF_ELF_MENU_EFFICIENCY;
            case SPEED:
                return NewYearI18n.ELF_ELF_MENU_WORK_SPEED;
            case CAPACITY:
                return NewYearI18n.ELF_ELF_MENU_CAPACITY;
            case DELIVERY_SPEED:
                return NewYearI18n.COMMON_DELIVERY;
            default:
                return type.name();
        }
    }

    private String sectionResource(ElfSection section) {
        switch (section) {
            case WOOD:
                return NewYearI18n.COMMON_WOOD;
            case FLOWERS:
                return NewYearI18n.COMMON_FLOWERS;
            case GIFTS:
                return NewYearI18n.COMMON_GIFTS;
            default:
                return section.name();
        }
    }

    private String cargoText(ElfSectionView section, ElfSlotView slot) {
        if (section != null && section.getSection() == ElfSection.GIFTS) {
            return SimulatorI18n.of(NewYearI18n.ELF_ELF_MENU_PACKING_PENDING, formatted(slot.getStoredAmount()));
        }
        return SimulatorI18n.of(NewYearI18n.ELF_ELF_MENU_CARGO, formatted(slot.getStoredAmount()), formatNumber(slot.getCapacity()));
    }

    private String statusName(ElfStatus status) {
        if (status == null) {
            return NewYearI18n.ELF_ELF_MENU_UNKNOWN_LOWER;
        }

        switch (status) {
            case IDLE:
                return NewYearI18n.ELF_ELF_MENU_STATE_READY;
            case WORKING:
                return NewYearI18n.ELF_ELF_MENU_STATE_WORKING;
            case DELIVERING:
                return NewYearI18n.ELF_ELF_MENU_STATE_DELIVERING;
            case WAITING_FOR_MATERIALS:
                return NewYearI18n.ELF_ELF_MENU_STATE_NO_MATERIALS;
            case INVENTORY_FULL:
                return NewYearI18n.ELF_ELF_MENU_STATE_NO_SPACE;
            case WAITING_FOR_ENERGY:
                return NewYearI18n.ELF_ELF_MENU_STATE_WAITING_ENERGY;
            case PAUSED:
                return NewYearI18n.ELF_ELF_MENU_STATE_PAUSED;
            case MOVING_TO_WORK:
                return NewYearI18n.ELF_ELF_MENU_GOING_TO_RESOURCE;
            case MOVING_TO_DELIVERY:
                return NewYearI18n.ELF_ELF_MENU_GOING_TO_DELIVER;
            case UNAVAILABLE:
                return NewYearI18n.ELF_ELF_MENU_UNAVAILABLE;
            default:
                return NewYearI18n.ELF_ELF_MENU_UNKNOWN;
        }
    }

    private String statusColor(ElfStatus status) {
        if (status == null) {
            return "§7";
        }

        switch (status) {
            case WORKING:
                return "§a";
            case DELIVERING:
                return "§b";
            case WAITING_FOR_MATERIALS:
            case INVENTORY_FULL:
            case WAITING_FOR_ENERGY:
                return "§e";
            case PAUSED:
                return "§6";
            case UNAVAILABLE:
                return "§8";
            default:
                return "§f";
        }
    }

    private String formatUpgradeValue(ElfUpgradeType type, double value) {
        if (type == ElfUpgradeType.SPEED || type == ElfUpgradeType.DELIVERY_SPEED) {
            return SimulatorI18n.of(NewYearI18n.ELF_ELF_MENU_SECONDS, formatNumber(value));
        }

        return formatNumber(value);
    }

    private String formatted(BigNumber value) {
        return value == null ? "0" : value.getFormatted();
    }

    private String formatNumber(double value) {
        long rounded = Math.round(value);

        if (Math.abs(value - rounded) < 0.000001) {
            return String.valueOf(rounded);
        }

        return String.format(Locale.US, "%.1f", value);
    }

    private String formatDuration(long milliseconds) {
        return SimulatorI18n.of(NewYearI18n.ELF_ELF_MENU_SECONDS, formatNumber(milliseconds/1_000.0));
    }

    private String formatClock(long milliseconds) {
        long totalSeconds = Math.max(0, (milliseconds + 999) / 1_000);

        return String.format(
                Locale.US,
                "%02d:%02d",
                totalSeconds / 60,
                totalSeconds % 60
        );
    }

    private enum DetailsTab {
        OVERVIEW,
        UPGRADES,
        SETTINGS
    }

    private final class SlotCard {

        private final Button button = new Button()
                .setSize(SLOT_SIZE)
                .setCarveSize(2);

        private final Image head = new Image()
                .setSize(ELF_HEAD_SIZE)
                .setPos(new V3(30, 9))
                .setEnabled(false);

        private final Container emptyIcon = new Container()
                .setSize(SLOT_SIZE)
                .setInteractive(false)
                .addChild(
                        new Rectangle()
                                .setSize(new V3(30, 8))
                                .setPos(new V3(35, 25))
                                .setColor(Palette.WHITE),
                        new Rectangle()
                                .setSize(new V3(8, 30))
                                .setPos(new V3(46, 14))
                                .setColor(Palette.WHITE)
                );

        private final Text title = new Text()
                .setFont(Font.MINECRAFT_FIVE)
                .setScale(0.9)
                .setPos(new V3(8, 3));

        private final Text subtitle = new Text()
                .setScale(0.8)
                .setColor(NewYearMenuTheme.MUTED)
                .setPos(new V3(8, 22));

        private final CarvedRectangle selection = new CarvedRectangle()
                .setSize(SLOT_SIZE)
                .setCarveSize(2)
                .setColor(Palette.BLUE_LIGHT.alpha(0.01))
                .setOutlineColor(Palette.BLUE_LIGHT)
                .setInteractive(false)
                .setEnabled(false);

        private final CarvedRectangle indicator = new CarvedRectangle()
                .setSize(new V3(10, 10))
                .setPos(new V3(84, 5))
                .setCarveSize(5)
                .setInteractive(false);

        private ElfSectionView section;
        private ElfSlotView slot;

        private ButtonColor appliedColor;
        private String appliedTexture;
        private String tooltip = "";

        private SlotCard() {
            CarvedRectangle caption = new CarvedRectangle()
                    .setSize(new V3(SLOT_SIZE.getX(), 40))
                    .setPos(new V3(0, SLOT_SIZE.getY() - 40))
                    .setCarveSize(2)
                    .setColor(NewYearMenuTheme.CARD)
                    .addChild(title, subtitle);

            button.addChild(
                    head,
                    emptyIcon,
                    caption,
                    selection,
                    indicator
            );

            NewYearTooltips.text(button, () -> tooltip);

            button.registerEvent(ButtonLeftActionEvent.class, event -> {
                if (requestPending || section == null || slot == null) {
                    return;
                }

                if (selectedSection == section.getSection() && selectedSlotIndex == slot.getIndex()) {
                    return;
                }

                selectedSection = section.getSection();
                selectedSlotIndex = slot.getIndex();
                selectedUpgradeType = null;
                detailsTab = DetailsTab.OVERVIEW;

                render();
            });
        }

        private void update(ElfSectionView section, ElfSlotView slot) {
            this.section = section;
            this.slot = slot;

            boolean selected = selectedSection == section.getSection() && selectedSlotIndex == slot.getIndex();

            boolean donate = slot.getType() == ElfSlotType.DONATE;

            ButtonColor color = donate
                    ? ButtonColor.PURPLE : selected
                    ? NewYearMenuTheme.PRIMARY : NewYearMenuTheme.NEUTRAL;

            if (!Objects.equals(appliedColor, color)) {
                button.setButtonColorInstant(color);
                appliedColor = color;
            }

            if (button.getPos().getX() != slot.getMapX() || button.getPos().getY() != slot.getMapY()) {
                button.setPos(new V3(slot.getMapX(), slot.getMapY()));
            }

            selection.setEnabled(selected);
            emptyIcon.setEnabled(!slot.isOccupied());

            String texturePath = slot.isOccupied() ? slot.getSlotTexturePath() : null;

            if (!Objects.equals(appliedTexture, texturePath)) {
                ResourceLocation texture = texturePath == null ? null : SimulatorTexture.resolve(texturePath);

                if (texture != null) {
                    head.setTexture(texture);
                }

                head.setEnabled(texture != null);
                appliedTexture = texturePath;
            }

            setTextIfChanged(
                    title,
                    SimulatorI18n.of(slot.isOccupied() ? NewYearI18n.ELF_ELF_MENU_ELF_PREFIX : NewYearI18n.ELF_ELF_MENU_SLOT_PREFIX, slot.getIndex() + 1)
            );

            setTextIfChanged(
                    subtitle,
                    slot.isOccupied()
                            ? SimulatorI18n.of(NewYearI18n.ELF_ELF_MENU_PER_CYCLE_SUFFIX, formatNumber(slot.getEfficiency()))
                            : slot.isAvailable() ? NewYearI18n.COMMON_FREE : NewYearI18n.ELF_ELF_MENU_CLOSED
            );

            indicator.setEnabled(slot.isOccupied());

            Color indicatorColor;

            if (slot.isPaused()
                    || slot.getStatus() == ElfStatus.PAUSED
                    || slot.getStatus() == ElfStatus.WAITING_FOR_ENERGY
                            || slot.getStatus() == ElfStatus.WAITING_FOR_MATERIALS
                            || slot.getStatus() == ElfStatus.INVENTORY_FULL) {
                indicatorColor = MinecraftColor.MINECRAFT_6;
            } else if (slot.getStatus() == ElfStatus.DELIVERING) {
                indicatorColor = Palette.BLUE_LIGHT;
            } else if (slot.getStatus() == ElfStatus.WORKING) {
                indicatorColor = Palette.GREEN;
            } else {
                indicatorColor = Palette.GRAY;
            }

            if (!Objects.equals(indicator.getColor(), indicatorColor)) {
                indicator.setColor(indicatorColor);
            }

            tooltip = TextUtil.getLocalizedText(SimulatorI18n.of(NewYearI18n.ELF_ELF_MENU_SLOT_TOOLTIP,
                    section.getDisplayName(), slot.getIndex() + 1));

            if (donate) {
                tooltip += TextUtil.getLocalizedText(NewYearI18n.ELF_ELF_MENU_SLOT_TOOLTIP_EXTRA);
            }

            if (slot.isOccupied()) {
                tooltip += TextUtil.getLocalizedText(SimulatorI18n.of(NewYearI18n.ELF_ELF_MENU_SLOT_TOOLTIP_STATUS,
                        slot.isPaused() ? NewYearI18n.ELF_ELF_MENU_STATE_PAUSED : statusName(slot.getStatus())));
            } else {
                tooltip += TextUtil.getLocalizedText(slot.isAvailable()
                        ? NewYearI18n.ELF_ELF_MENU_SLOT_TOOLTIP_NOT_HIRED : NewYearI18n.ELF_ELF_MENU_SLOT_TOOLTIP_LOCKED);
            }
        }
    }

    private void setTextIfChanged(Text text, String value) {
        if (!Objects.equals(text.getOriginalText(), value)) {
            text.setValue(value);
        }
    }
}
