package dev.jhonnik.newyear.elf.menu;

import dev.matswuuu.simulator.element.Wrapper;

import dev.jhonnik.newyear.elf.*;
import dev.jhonnik.newyear.i18n.NewYearI18n;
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
import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.rare.Rarity;
import dev.matswuuu.simulator.tutorial.TutorialSequence;
import dev.matswuuu.simulator.tutorial.hint.UIHintElement;
import dev.matswuuu.simulator.util.NumberUtils;
import dev.xdark.clientapi.render.font.Font;
import dev.xdark.clientapi.resource.ResourceLocation;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.color.palette.ButtonColor;
import gg.cristalix.enginex.color.palette.Palette;
import gg.cristalix.enginex.element.*;
import gg.cristalix.enginex.element.button.Button;
import gg.cristalix.enginex.element.carved.CarvedRectangle;
import gg.cristalix.enginex.element.carved.ProgressBar;
import gg.cristalix.enginex.element.layout.type.HorizontalLayout;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;
import gg.cristalix.enginex.element.scrollview.type.VerticalScrollView;
import gg.cristalix.enginex.element.selector.Switcher;
import gg.cristalix.enginex.event.element.ButtonLeftActionEvent;
import gg.cristalix.enginex.event.element.SwitcherUpdateEvent;
import gg.cristalix.enginex.event.tick.PreTickEvent;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;
import gg.cristalix.enginex.util.TextUtil;

import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeoutException;

public final class ElfMenu extends AbstractMenu {

    private static final double CONTENT_WIDTH = 1194;
    private static final double PANEL_HEIGHT = 480;
    private static final double GAP = 14;
    private static final double PLACES_WIDTH = 340;
    private static final double DETAILS_WIDTH = CONTENT_WIDTH - PLACES_WIDTH - GAP;

    private static final double DETAILS_INSET = 14;
    private static final double DETAILS_CONTENT_WIDTH = DETAILS_WIDTH - DETAILS_INSET * 2;
    private static final double INNER_TEXT_WIDTH = DETAILS_CONTENT_WIDTH - 24;

    private static final V3 PLACES_SIZE = new V3(PLACES_WIDTH, PANEL_HEIGHT);
    private static final V3 DETAILS_SIZE = new V3(DETAILS_WIDTH, PANEL_HEIGHT);
    private static final double PLACES_INSET = 14;
    private static final double PLACE_ROW_WIDTH = PLACES_WIDTH - PLACES_INSET * 2 - 14;
    private static final double PLACE_ROW_HEIGHT = 48;
    private static final V3 PLACE_ICON_SIZE = new V3(40, 40);
    private static final V3 PLACE_HEAD_SIZE = new V3(32, 32);
    private static final double LOCATIONS_HEIGHT = 38;

    private static final double FOOTER_INSET = 12;
    private static final double FOOTER_HEIGHT = 58;
    private static final double DONATE_BUTTON_WIDTH = 144;
    private static final double DONATE_BUTTON_HEIGHT = 38;
    private static final double DONATE_BUTTON_GAP = 8;
    private static final double FOOTER_SECTION_GAP = 14;
    private static final double ENERGY_BAR_HEIGHT = 16;

    // Working area: place title, elf card, tabs, tab content, pause button
    private static final double HERO_Y = 28;
    private static final double HERO_HEIGHT = 84;
    private static final double PAUSE_HEIGHT = 38;
    private static final double TAB_HEIGHT = 38;
    private static final double TABS_Y = HERO_Y + HERO_HEIGHT + 10;
    private static final double TAB_CONTENT_Y = TABS_Y + TAB_HEIGHT + 12;
    private static final double DETAILS_BOTTOM = PANEL_HEIGHT - DETAILS_INSET * 2;

    private static final double CONTENT_BOTTOM = DETAILS_BOTTOM - PAUSE_HEIGHT - 10;

    private static final double PLACES_LIST_Y = 56;
    private static final double COLUMN_WIDTH = (DETAILS_CONTENT_WIDTH - GAP) / 2;
    private static final double ACTION_BUTTON_HEIGHT = 38;
    private static final double UPGRADE_CARD_WIDTH = (DETAILS_CONTENT_WIDTH - 10) / 2;
    private static final double UPGRADE_CARD_HEIGHT = 104;
    private static final long DONATE_REQUEST_TIMEOUT_MILLIS = 10_000L;
    private static final String DONATE_PRODUCT_REQUEST_CHANNEL = "sim:req-don-prod";
    private static final String DONATE_PRODUCT_RESPONSE_CHANNEL = "sim:res-don-prod";
    private final Map<CompletableFuture<RequestDonateProductPayload>, Long> donateRequestDeadlines = new HashMap<>();
    private final DonateModal donateModal = new DonateModal();
    // Локации — Switcher на всю ширину, как категории в GlossaryMenu / AwakeningMenu core
    private final Switcher locationSwitcher = new Switcher("");
    private final Text noLocationsText = new Text(NewYearI18n.ELF_ELF_MENU_NO_LOCATIONS)
            .setColor(Palette.RED)
            .setOriginAndAlign(Relative.LEFT)
            .setEnabled(false);
    private final VerticalScrollView<VerticalLayout> placesScroll = new VerticalScrollView<>(VerticalLayout.class);
    private final CarvedRectangle placesPanel = new CarvedRectangle()
            .setSize(PLACES_SIZE)
            .setCarveSize(4)
            .setColor(NewYearMenuTheme.PANEL)
            .setOutlineColor(NewYearMenuTheme.BORDER);
    private final Container detailsContent = new Container()
            .setSize(new V3(DETAILS_CONTENT_WIDTH, PANEL_HEIGHT - DETAILS_INSET * 2))
            .setPos(new V3(DETAILS_INSET, DETAILS_INSET));
    private final CarvedRectangle detailsPanel = new CarvedRectangle()
            .setSize(DETAILS_SIZE)
            .setCarveSize(4)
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
    private final ProgressBar energyBar = new ProgressBar()
            .setSize(new V3(CONTENT_WIDTH - FOOTER_INSET * 2, ENERGY_BAR_HEIGHT))
            .setCarveSize(2)
            .setInset(2);
    private final ProgressBar actionProgress = new ProgressBar()
            .setSize(new V3(DETAILS_CONTENT_WIDTH, 18))
            .setCarveSize(2)
            .setInset(2)
            .setAutoTextOnTimer(false);
    private final ProgressBar cargoProgress = new ProgressBar()
            .setSize(new V3(DETAILS_CONTENT_WIDTH, 10))
            .setCarveSize(2)
            .setInset(1);
    private final Text actionTimerText = new Text().setColor(Palette.GREEN);
    private final Container donateButtons = new Container()
            .setSize(new V3(0, DONATE_BUTTON_HEIGHT));
    private final Container footerHeader = new Container()
            .setSize(new V3(CONTENT_WIDTH - FOOTER_INSET * 2, 24))
            .setPos(new V3(FOOTER_INSET, 6));
    private final VerticalLayout content = new VerticalLayout().setSpacing(10);
    private final CarvedRectangle energyFooter = new CarvedRectangle()
            .setSize(new V3(CONTENT_WIDTH, FOOTER_HEIGHT))
            .setCarveSize(4)
            .setColor(NewYearMenuTheme.PANEL)
            .setOutlineColor(NewYearMenuTheme.BORDER);
    private final Map<String, PlaceRow> placeRows = new HashMap<>();
    private List<ElfLocationView> switcherLocations = Collections.emptyList();
    private boolean updatingLocations;
    private int pendingDonateRequests;
    private double energyBarWidth = CONTENT_WIDTH - FOOTER_INSET * 2;
    private List<String> renderedDonateProducts = Collections.emptyList();
    private int donateRenderVersion;
    private ElfMenuPayload payload;
    private String selectedWorldId;
    private ElfSection selectedSection;
    private int selectedSlotIndex = -1;
    private ElfUpgradeType selectedUpgradeType;
    private DetailsTab detailsTab = DetailsTab.OVERVIEW;
    private boolean requestPending;
    private boolean closeSent;
    private List<Object> renderedPlacesKey;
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

        placesScroll.setSize(new V3(PLACE_ROW_WIDTH, PANEL_HEIGHT - PLACES_LIST_Y - PLACES_INSET));
        placesScroll.getLayout().setSpacing(6);
        placesScroll.getBar().setColor(NewYearMenuTheme.SCROLL_TRACK);
        placesScroll.getHandle().setColor(NewYearMenuTheme.SCROLL_HANDLE);
        placesPanel.addChild(
                workingCountText.setPos(new V3(PLACES_INSET, 10)),
                energyDemandText.setPos(new V3(PLACES_INSET, 30)),
                new Rectangle()
                        .setSize(new V3(PLACES_WIDTH - PLACES_INSET * 2, 1))
                        .setPos(new V3(PLACES_INSET, PLACES_LIST_Y - 7))
                        .setColor(NewYearMenuTheme.BORDER),
                new Wrapper(placesScroll).setPos(new V3(PLACES_INSET, PLACES_LIST_Y))
        );

        HorizontalLayout body = new HorizontalLayout()
                .setSpacing(GAP)
                .addChild(placesPanel, detailsPanel);

        Container tabsArea = new Container()
                .setSize(new V3(CONTENT_WIDTH, LOCATIONS_HEIGHT))
                .addChild(locationSwitcher, noLocationsText);

        locationSwitcher.setOriginAndAlign(Relative.LEFT);
        locationSwitcher.registerEvent(SwitcherUpdateEvent.class, event -> {
            if (updatingLocations) {
                return;
            }

            int index = event.getIndex();

            if (index >= 0 && index < switcherLocations.size()) {
                selectLocation(switcherLocations.get(index));
            }

            syncLocationSelection(false);
        });

        Container topRow = tabsArea;

        footerHeader.addChild(
                energyText.setOriginAndAlign(Relative.LEFT),
                energyStateText
                        .setOriginAndAlign(Relative.RIGHT)
                        .setPos(new V3(-8, 0))
        );

        energyBar.setPos(new V3(FOOTER_INSET, 34));
        energyBar.setColor(NewYearMenuTheme.CARD);
        energyBar.getBar().setColor(Palette.GREEN);
        energyBar.setText("");

        actionProgress.setColor(NewYearMenuTheme.CARD);
        actionProgress.getBar().setColor(NewYearMenuTheme.TITLE);
        actionProgress.setText("");

        cargoProgress.setColor(NewYearMenuTheme.CARD);
        cargoProgress.getBar().setColor(Palette.GREEN);
        cargoProgress.setText("");

        energyFooter.addChild(footerHeader, energyBar, donateButtons);
        updateFooterLayout(0);

        content.addChild(topRow, body, energyFooter);

        getRootElement().addChild(content);

        setHeader(NewYearI18n.COMMON_ELF_MANAGEMENT);
        balanceText.setPos(new V3(-14, 0)).setOriginAndAlign(Relative.RIGHT);
        header.getBackgroundCarved().addChild(balanceText);

        detailsPanel.registerEvent(PreTickEvent.class, event -> updateActionTimer());
        registerEvent(PreTickEvent.class, event -> expireDonateRequests());

        addModal(donateModal);
        donateModal.setOnEscapeClose(donateModal::close);

        renderEmptyDetails();

        UIHintElement placesHint = new UIHintElement("places").follow(placesPanel)
                .setText(NewYearI18n.ELF_TUTORIAL_PLACES)
                .setTextOriginAndAlign(Relative.LEFT, Relative.RIGHT);
        UIHintElement workerHint = new UIHintElement("worker").follow(detailsPanel)
                .setText(NewYearI18n.ELF_TUTORIAL_WORKER)
                .setTextOriginAndAlign(Relative.TOP, Relative.BOTTOM);
        UIHintElement energyHint = new UIHintElement("energy").follow(energyBar)
                .setText(NewYearI18n.ELF_TUTORIAL_ENERGY)
                .setTextOriginAndAlign(Relative.BOTTOM, Relative.TOP);
        placesPanel.addChild(placesHint);
        detailsPanel.addChild(workerHint);
        energyFooter.addChild(energyHint);
        TutorialSequence tutorial = new TutorialSequence("new-year-elves", placesHint, workerHint, energyHint);
        addTutorialSequence(tutorial);
        setInfoSequence(tutorial);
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

        renderedPlacesKey = null;
        renderedLocationsKey = null;
        renderedDetailsKey = null;

        placeRows.clear();
        placesScroll.clearChildren();
        switcherLocations = Collections.emptyList();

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

        normalizeSelection();
        render();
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
        energyBar.setSize(new V3(energyBarWidth, ENERGY_BAR_HEIGHT));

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

        energyBar.setProgressInstant(ratio);
    }

    /**
     * Fails the donate price requests that got no answer in time. Runs on the client tick, no extra thread.
     */
    private void expireDonateRequests() {
        if (donateRequestDeadlines.isEmpty()) {
            return;
        }

        long now = System.currentTimeMillis();
        for (Map.Entry<CompletableFuture<RequestDonateProductPayload>, Long> entry : new ArrayList<>(donateRequestDeadlines.entrySet())) {
            if (now >= entry.getValue()) {
                entry.getKey().completeExceptionally(new TimeoutException("Elf donate request timed out"));
            }
        }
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
                return DONATE_PRODUCT_RESPONSE_CHANNEL;
            }

            @Override
            public void onReceived(RequestDonateProductPayload response) {
                if (productId.equals(response.getProductId())
                        && response.getCount() == 1) {
                    future.complete(response);
                }
            }
        };

        service.registerListener(listener);
        donateRequestDeadlines.put(future, System.currentTimeMillis() + DONATE_REQUEST_TIMEOUT_MILLIS);

        future.whenComplete((response, error) -> Enginex.getMinecraft().execute(() -> {
            donateRequestDeadlines.remove(future);
            service.unregisterListener(listener);
        }));

        try {
            service.sendJson(
                    DONATE_PRODUCT_REQUEST_CHANNEL,
                    new RequestDonateProductPayload(productId, 1)
            );
        } catch (RuntimeException exception) {
            future.completeExceptionally(exception);
        }

        return future;
    }

    private String donateProductId(ElfDonateProduct.Role role) {
        if (payload == null || payload.getDonateProducts() == null) {
            return null;
        }
        for (ElfDonateProduct product : payload.getDonateProducts()) {
            if (product.getRole() == role) {
                return product.getProductId();
            }
        }
        return null;
    }

    private void openDonatePurchase(String productId) {
        if (productId == null || requestPending || pendingDonateRequests > 0) {
            return;
        }

        donateModal.load(productId, 1);
        donateModal.open();
    }

    private void renderDonateButtons() {
        List<ElfDonateProduct> available = payload.getDonateProducts();
        List<ElfDonateProduct> products = new ArrayList<>();
        List<String> productIds = new ArrayList<>();

        if (available != null) {
            for (ElfDonateProduct product : available) {
                if (!product.isOwned() && donateButtonName(product.getRole()) != null) {
                    products.add(product);
                    productIds.add(product.getProductId());
                }
            }
        }

        if (productIds.equals(renderedDonateProducts)) {
            return;
        }

        renderedDonateProducts = productIds;
        int version = ++donateRenderVersion;

        donateButtons.clearChildren();

        pendingDonateRequests = products.size();
        updateFooterLayout(products.size());

        if (products.isEmpty()) {
            return;
        }

        pendingDonateRequests = products.size();
        for (int index = 0; index < products.size(); index++) {
            ElfDonateProduct product = products.get(index);
            String productId = product.getProductId();

            Button button = new Button()
                    .setSize(new V3(DONATE_BUTTON_WIDTH, DONATE_BUTTON_HEIGHT))
                    .setPos(new V3(index * (DONATE_BUTTON_WIDTH + DONATE_BUTTON_GAP), 0))
                    .setCarveSize(2)
                    .setButtonColorInstant(AbstractMenu.FEATURE_BUTTON)
                    .setActive(false);

            NewYearTooltips.text(
                    button,
                    () -> TextUtil.getLocalizedText(donateButtonName(product.getRole()))
                            + "\n§7" + TextUtil.getLocalizedText(donateButtonDescription(product.getRole()))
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

    /**
     * Title of the button of a donate product, {@code null} for products the menu has no button for.
     */
    private String donateButtonName(ElfDonateProduct.Role role) {
        if (role == null) {
            return null;
        }
        switch (role) {
            case OFFLINE_WORK:
                return NewYearI18n.ELF_ELF_MENU_OFFLINE_WORK;
            case EXTRA_ENERGY:
                return NewYearI18n.ELF_ELF_MENU_EXTRA_ENERGY;
            case FAST_ENERGY_RECOVERY:
                return NewYearI18n.ELF_ELF_MENU_FAST_REGENERATION;
            default:
                return null;
        }
    }

    private String donateButtonDescription(ElfDonateProduct.Role role) {
        switch (role) {
            case OFFLINE_WORK:
                return NewYearI18n.ELF_ELF_MENU_OFFLINE_WORK_DESCRIPTION;
            case EXTRA_ENERGY:
                return NewYearI18n.ELF_ELF_MENU_EXTRA_ENERGY_DESCRIPTION;
            case FAST_ENERGY_RECOVERY:
                return NewYearI18n.ELF_ELF_MENU_FAST_REGENERATION_DESCRIPTION;
            default:
                return "";
        }
    }

    private void render() {
        renderHeader();
        renderLocations();
        renderPlaces();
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
            energyBar.getBar().setColor(Palette.RED);
            energyStateText
                    .setValue(SimulatorI18n.of(NewYearI18n.ELF_ELF_MENU_RESUME_THRESHOLD, formatNumber(payload.getRestartThreshold())))
                    .setColor(Palette.RED);
        } else {
            energyBar.getBar().setColor(Palette.GREEN);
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

        List<ElfLocationView> list = new ArrayList<>(locations());
        boolean empty = list.isEmpty();

        locationSwitcher.setEnabled(!empty);
        noLocationsText.setEnabled(empty);

        if (empty) {
            switcherLocations = Collections.emptyList();
            return;
        }

        List<String> names = new ArrayList<>();

        for (ElfLocationView location : list) {
            names.add(location.getDisplayName());
        }

        updatingLocations = true;

        try {
            if (!sameLocations(list)) {
                switcherLocations = list;
                locationSwitcher.setNames(names);
                locationSwitcher.setSize(new V3(CONTENT_WIDTH, LOCATIONS_HEIGHT));

                double segmentWidth = locationSwitcher.getSizeX() / locationSwitcher.getSwitcherElements().size();
                locationSwitcher.getSwitcherElements().forEach(element -> element.setSizeX(segmentWidth));
            } else {
                switcherLocations = list;
            }

            for (int index = 0; index < list.size(); index++) {
                ElfLocationView location = list.get(index);

                locationSwitcher.setActive(index, location.isAvailable());
                NewYearTooltips.text(
                        locationSwitcher.getChild(index),
                        SimulatorI18n.of(NewYearI18n.ELF_LOCATION_HINT, location.getDisplayName(),
                                location.isAvailable()
                                        ? NewYearI18n.ELF_ELF_MENU_LOCATION_TAB_OPEN_HINT
                                        : NewYearI18n.ELF_ELF_MENU_LOCATION_TAB_LOCKED_HINT)
                );
            }

            syncLocationSelection(true);
        } finally {
            updatingLocations = false;
        }
    }

    private boolean sameLocations(List<ElfLocationView> list) {
        if (switcherLocations.size() != list.size()) {
            return false;
        }

        for (int index = 0; index < list.size(); index++) {
            ElfLocationView shown = switcherLocations.get(index);
            ElfLocationView next = list.get(index);

            if (!Objects.equals(shown.getWorldId(), next.getWorldId())
                    || !Objects.equals(shown.getDisplayName(), next.getDisplayName())) {
                return false;
            }
        }

        return true;
    }

    /**
     * Выделение переключателя всегда показывает фактически выбранную локацию (в том числе после отказа выбора).
     */
    private void syncLocationSelection(boolean force) {
        for (int index = 0; index < switcherLocations.size(); index++) {
            if (Objects.equals(switcherLocations.get(index).getWorldId(), selectedWorldId)) {
                if (force || locationSwitcher.getSelected() != index) {
                    boolean updating = updatingLocations;
                    updatingLocations = true;
                    locationSwitcher.setSelectedInstant(index, false);
                    updatingLocations = updating;
                }
                return;
            }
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

    private void renderPlaces() {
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

            for (ElfSlotView slot : orderedSlots(section)) {
                nextKey.add(Arrays.<Object>asList(section.getSection(), slot.getIndex()));
            }
        }

        if (!Objects.equals(renderedPlacesKey, nextKey)) {
            placesScroll.clearChildren();
            placeRows.clear();

            if (location == null || !location.isAvailable()) {
                placesScroll.addChild(new Text(NewYearI18n.ELF_ELF_MENU_LOCATION_UNAVAILABLE).setColor(Palette.RED));
            } else {
                for (ElfSectionView section : sections(location)) {
                    placesScroll.addChild(sectionHeader(section));

                    for (ElfSlotView slot : orderedSlots(section)) {
                        PlaceRow row = new PlaceRow();
                        placeRows.put(slotKey(section.getSection(), slot.getIndex()), row);
                        row.update(section, slot);
                        placesScroll.addChild(row.button);
                    }
                }
            }

            renderedPlacesKey = nextKey;
            return;
        }

        for (ElfSectionView section : sections(location)) {
            for (ElfSlotView slot : slots(section)) {
                PlaceRow row = placeRows.get(slotKey(section.getSection(), slot.getIndex()));

                if (row != null) {
                    row.update(section, slot);
                }
            }
        }
    }

    private List<ElfSlotView> orderedSlots(ElfSectionView section) {
        List<ElfSlotView> ordered = new ArrayList<>(slots(section));
        ordered.sort(Comparator.comparingInt(ElfSlotView::getIndex));
        return ordered;
    }

    /**
     * Заголовок секции в списке: только ресурс и уровень — «Древесина 1 ур.».
     */
    private Container sectionHeader(ElfSectionView section) {
        return new Container()
                .setSize(new V3(PLACE_ROW_WIDTH, 24))
                .addChild(
                        fitText(SimulatorI18n.of(NewYearI18n.ELF_ELF_MENU_ELF_LEVEL, sectionResource(section.getSection()), section.getResourceLevel()),
                                1, PLACE_ROW_WIDTH, 17)
                                .setColor(NewYearMenuTheme.TITLE)
                                .setPos(new V3(0, 5))
                );
    }

    private String slotKey(ElfSection section, int index) {
        return section.name() + ":" + index;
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
        resetActionProgress();

        if (section == null || slot == null) {
            renderEmptyDetails();
        } else {
            detailsContent.addChild(
                    sectionTitle(
                            SimulatorI18n.of(NewYearI18n.ELF_ELF_MENU_SECTION_SLOT, section.getDisplayName(), (slot.getIndex() + 1)),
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

        double capacity = slot.getCapacity();
        double stored = slot.getStoredAmount() == null ? 0 : slot.getStoredAmount().toDouble();
        cargoProgress.setProgress(capacity <= 0 ? 0 : Math.max(0, Math.min(1, stored / capacity)));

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
        boolean donate = slot.getType() == ElfSlotType.DONATE;

        detailsContent.addChild(heroCard(
                new Image(SimulatorTexture.LOCK).setSize(new V3(40, 40)),
                donate ? NewYearI18n.ELF_ELF_MENU_EXTRA_SLOT : NewYearI18n.ELF_ELF_MENU_SLOT_LOCKED,
                section.getElfDisplayName(),
                null,
                0
        ));

        if (donate) {
            detailsContent.addChild(
                    fitText(NewYearI18n.ELF_ELF_MENU_EXTRA_SLOT_HINT, 1, DETAILS_CONTENT_WIDTH, 18)
                            .setColor(NewYearMenuTheme.MUTED)
                            .setPos(new V3(0, HERO_Y + HERO_HEIGHT + 14))
            );

            Button purchase = bottomButton(NewYearI18n.ELF_ELF_MENU_BUY_EXTRA_SLOTS, AbstractMenu.FEATURE_BUTTON);
            NewYearTooltips.text(purchase, NewYearI18n.ELF_ELF_MENU_EXTRA_SLOTS_TOOLTIP);
            purchase.registerEvent(ButtonLeftActionEvent.class, event -> openDonatePurchase(donateProductId(ElfDonateProduct.Role.EXTRA_SLOT)));
            detailsContent.addChild(purchase);
            return;
        }

        BigNumber cost = slot.getSlotPurchaseCost();

        detailsContent.addChild(
                fitText(cost == null ? NewYearI18n.ELF_ELF_MENU_OPEN_PREVIOUS_FIRST : NewYearI18n.ELF_ELF_MENU_HIRE_AFTER_OPEN_HINT,
                        1, DETAILS_CONTENT_WIDTH, 18)
                        .setColor(NewYearMenuTheme.MUTED)
                        .setPos(new V3(0, HERO_Y + HERO_HEIGHT + 14))
        );

        if (cost == null) {
            return;
        }

        Button purchase = bottomButton(SimulatorI18n.of(NewYearI18n.ELF_ELF_MENU_OPEN_FOR, formatted(cost)), NewYearMenuTheme.PRIMARY);
        NewYearTooltips.text(purchase, SimulatorI18n.of(NewYearI18n.ELF_ELF_MENU_OPEN_SLOT_TOOLTIP, formatted(cost)));
        purchase.registerEvent(
                ButtonLeftActionEvent.class,
                event -> confirmPurchase(ElfMenuAction.PURCHASE_SLOT, section, slot, cost, NewYearI18n.ELF_ELF_MENU_OPEN_SLOT)
        );
        detailsContent.addChild(purchase);
    }

    private void renderFreeSlot(ElfSectionView section, ElfSlotView slot) {
        detailsContent.addChild(heroCard(
                headImage(slot.getSlotTexturePath(), 56, 0.55),
                NewYearI18n.ELF_ELF_MENU_FREE_SLOT,
                section.getElfDisplayName(),
                null,
                0
        ));

        detailsContent.addChild(new VerticalLayout()
                .setSpacing(8)
                .setPos(new V3(0, HERO_Y + HERO_HEIGHT + 14))
                .addChild(
                        sectionTitle(NewYearI18n.ELF_ELF_MENU_DESCRIPTION),
                        fitText(section.getElfDescription(), 1, DETAILS_CONTENT_WIDTH, 18).setColor(NewYearMenuTheme.MUTED)
                ));

        BigNumber cost = slot.getElfPurchaseCost();

        if (cost != null) {
            Button hire = bottomButton(SimulatorI18n.of(NewYearI18n.ELF_ELF_MENU_HIRE_FOR, formatted(cost)), NewYearMenuTheme.PRIMARY);
            hire.registerEvent(
                    ButtonLeftActionEvent.class,
                    event -> confirmPurchase(ElfMenuAction.PURCHASE_ELF, section, slot, cost, NewYearI18n.ELF_ELF_MENU_HIRE_ELF)
            );
            detailsContent.addChild(hire);
        }
    }

    private void renderElf(ElfSectionView section, ElfSlotView slot) {
        ElfStatus displayStatus = slot.isPaused() ? ElfStatus.PAUSED : slot.getStatus();

        Text statusText = new Text(SimulatorI18n.of(NewYearI18n.ELF_ELF_MENU_STATUS, statusColor(displayStatus), statusName(displayStatus)))
                .setScale(0.9);
        detailsStatusText = statusText;

        detailsContent.addChild(heroCard(
                headImage(slot.getSlotTexturePath(), 56, 1),
                section.getElfDisplayName(),
                SimulatorI18n.of(NewYearI18n.ELF_ELF_MENU_ELF_LEVEL, sectionResource(section.getSection()), section.getResourceLevel()),
                statusText,
                0
        ));

        renderPauseButton(section, slot);
        renderDetailsTabs(slot);

        if (detailsTab == DetailsTab.OVERVIEW) {
            renderOverview(section, slot);
        } else if (detailsTab == DetailsTab.SETTINGS && section.getSection() == ElfSection.GIFTS) {
            renderGiftSettings(section, slot);
        } else {
            renderUpgrades(section, slot);
        }
    }

    /**
     * Карточка-герой колонки деталей: иконка 84x84 слева, заголовок, подпись и строка состояния.
     */
    private CarvedRectangle heroCard(AbstractElement<?> icon, String title, String subtitle, Text state, double reservedRight) {
        double textX = HERO_HEIGHT + 6;
        double textWidth = DETAILS_CONTENT_WIDTH - textX - 12 - reservedRight;

        VerticalLayout text = new VerticalLayout()
                .setSpacing(5)
                .setPos(new V3(textX, 12))
                .addChild(
                        fitText(title, 1.1, textWidth, 20).setColor(NewYearMenuTheme.TITLE).setFont(Font.MINECRAFT_FIVE),
                        fitText(subtitle, 0.9, textWidth, 17).setColor(NewYearMenuTheme.MUTED)
                );

        if (state != null) {
            text.addChild(state);
        }

        CarvedRectangle iconFrame = new CarvedRectangle()
                .setSize(new V3(HERO_HEIGHT - 20, HERO_HEIGHT - 20))
                .setPos(new V3(10, 10))
                .setCarveSize(2)
                .setColor(AbstractMenu.SURFACE_ICON_BACKDROP)
                .setInteractive(false);

        if (icon != null) {
            icon.setOriginAndAlign(Relative.CENTER);
            iconFrame.addChild(icon);
        }

        return new CarvedRectangle()
                .setSize(new V3(DETAILS_CONTENT_WIDTH, HERO_HEIGHT))
                .setPos(new V3(0, HERO_Y))
                .setCarveSize(2)
                .setColor(NewYearMenuTheme.CARD)
                .addChild(iconFrame, text);
    }

    private Image headImage(String texturePath, double size, double alpha) {
        Image image = new Image().setSize(new V3(size, size)).setInteractive(false);
        ResourceLocation texture = texturePath == null ? null : SimulatorTexture.resolve(texturePath);

        if (texture == null) {
            image.setEnabled(false);
        } else {
            image.setTexture(texture);
            image.setAlpha(alpha);
        }

        return image;
    }

    private Button bottomButton(String value, ButtonColor color) {
        return fullButton(value, color, ACTION_BUTTON_HEIGHT)
                .setPos(new V3(0, DETAILS_BOTTOM - ACTION_BUTTON_HEIGHT));
    }

    private void resetActionProgress() {
        actionProgress.stopTimer();
        actionProgress.setProgressInstant(0);
        actionProgress.setText("");
    }

    private void renderDetailsTabs(ElfSlotView slot) {
        List<DetailsTab> tabs = new ArrayList<>(Arrays.asList(DetailsTab.OVERVIEW, DetailsTab.UPGRADES));
        List<String> names = new ArrayList<>(Arrays.asList(NewYearI18n.ELF_ELF_MENU_OVERVIEW, NewYearI18n.COMMON_UPGRADES));

        if (selectedSection == ElfSection.GIFTS) {
            tabs.add(DetailsTab.SETTINGS);
            names.add("i18n.simulator.settings.title");
        }

        Switcher switcher = new Switcher("");
        switcher.setNames(names);
        switcher.setSize(new V3(DETAILS_CONTENT_WIDTH, TAB_HEIGHT));
        switcher.setPos(new V3(0, TABS_Y));

        double segmentWidth = DETAILS_CONTENT_WIDTH / tabs.size();
        switcher.getSwitcherElements().forEach(element -> element.setSizeX(segmentWidth));
        switcher.setSelectedInstant(Math.max(0, tabs.indexOf(detailsTab)), false);

        switcher.registerEvent(SwitcherUpdateEvent.class, event -> {
            int index = event.getIndex();

            if (index < 0 || index >= tabs.size() || tabs.get(index) == detailsTab) {
                return;
            }

            detailsTab = tabs.get(index);

            if (detailsTab == DetailsTab.UPGRADES && (selectedUpgradeType == null || findUpgrade(slot, selectedUpgradeType) == null)) {
                selectedUpgradeType = firstUpgradeType(slot);
            }

            renderDetails();
        });

        detailsContent.addChild(switcher);
    }

    private void renderGiftSettings(ElfSectionView section, ElfSlotView slot) {
        ElfGiftSettings settings = slot.getGiftSettings() == null
                ? new ElfGiftSettings() : slot.getGiftSettings().copy();
        Container content = new Container()
                .setSize(new V3(DETAILS_CONTENT_WIDTH, CONTENT_BOTTOM - TAB_CONTENT_Y))
                .setPos(new V3(0, TAB_CONTENT_Y));
        content.addChild(sectionTitle(NewYearI18n.ELF_ELF_MENU_TOY_SELECTION));

        double orderWidth = (DETAILS_CONTENT_WIDTH - 8) / 2;
        Button rarityOrder = new Button(settings.isRareFirst() ? NewYearI18n.ELF_ELF_MENU_RARER_FIRST : NewYearI18n.ELF_ELF_MENU_COMMON_FIRST)
                .setSize(new V3(orderWidth, ACTION_BUTTON_HEIGHT)).setPos(new V3(0, 26));
        rarityOrder.setTooltip(NewYearI18n.ELF_ELF_MENU_SORT_HINT);
        rarityOrder.registerEvent(ButtonLeftActionEvent.class, event -> {
            ElfGiftSettings next = settings.copy();
            next.setRareFirst(!next.isRareFirst());
            sendGiftSettings(section, slot, next);
        });

        Button bonusOrder = new Button(settings.isBestBonusFirst() ? NewYearI18n.ELF_ELF_MENU_HIGHER_BONUS_FIRST : NewYearI18n.ELF_ELF_MENU_LOWER_BONUS_FIRST)
                .setSize(new V3(orderWidth, ACTION_BUTTON_HEIGHT)).setPos(new V3(orderWidth + 8, 26));
        bonusOrder.setTooltip(NewYearI18n.ELF_ELF_MENU_BONUS_HINT);
        bonusOrder.registerEvent(ButtonLeftActionEvent.class, event -> {
            ElfGiftSettings next = settings.copy();
            next.setBestBonusFirst(!next.isBestBonusFirst());
            sendGiftSettings(section, slot, next);
        });
        content.addChild(rarityOrder, bonusOrder, sectionTitle(NewYearI18n.ELF_ELF_MENU_ALLOWED_RARITIES, 74));

        double width = Math.floor((DETAILS_CONTENT_WIDTH - 16) / 6) * 2;
        Rarity[] rarities = Rarity.values();
        for (int index = 0; index < rarities.length; index++) {
            Rarity rarity = rarities[index];
            boolean allowed = settings.getAllowedRarities().contains(rarity);
            Button button = new Button(SimulatorI18n.of(NewYearI18n.COMMON_COLORED_NAME, allowed ? "✓ " : "✕ ", rarity.getDisplayName()))
                    .setSize(new V3(width, ACTION_BUTTON_HEIGHT))
                    .setPos(new V3((index % 3) * (width + 8), 100 + (index / 3) * (ACTION_BUTTON_HEIGHT + 8)))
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
                0.8, DETAILS_CONTENT_WIDTH, 15).setPos(new V3(0, 194)).setColor(NewYearMenuTheme.MUTED));
        detailsContent.addChild(content);
    }

    private void sendGiftSettings(ElfSectionView section, ElfSlotView slot, ElfGiftSettings settings) {
        ElfMenuActionPayload action = createSlotAction(ElfMenuAction.SET_GIFT_SETTINGS, section, slot);
        action.setGiftSettings(settings);
        send(action);
    }

    private void renderOverview(ElfSectionView section, ElfSlotView slot) {
        boolean gifts = section.getSection() == ElfSection.GIFTS;

        VerticalLayout process = new VerticalLayout()
                .setSpacing(6)
                .addChild(
                        sectionTitle(gifts ? NewYearI18n.ELF_ELF_MENU_GIFT_PACKING : NewYearI18n.ELF_ELF_MENU_WORK),
                        actionTimerText,
                        actionProgress,
                        detailsCargoText = workMetric(
                                cargoText(section, slot),
                                gifts ? NewYearI18n.ELF_ELF_MENU_CURRENT_CYCLE_HINT : NewYearI18n.ELF_ELF_MENU_CARGO_HINT,
                                DETAILS_CONTENT_WIDTH
                        )
                );

        if (!gifts) {
            process.addChild(cargoProgress);
        }

        VerticalLayout metrics = new VerticalLayout()
                .setSpacing(6)
                .addChild(
                        workMetric(
                                SimulatorI18n.of(NewYearI18n.ELF_ELF_MENU_PER_CYCLE, formatNumber(slot.getEfficiency())),
                                gifts ? NewYearI18n.ELF_ELF_MENU_PER_CYCLE_HINT : NewYearI18n.ELF_ELF_MENU_PER_CYCLE_RESOURCES_HINT,
                                COLUMN_WIDTH
                        ),
                        workMetric(
                                SimulatorI18n.of(gifts ? NewYearI18n.ELF_ELF_MENU_ENERGY_PER_GIFT : NewYearI18n.ELF_ELF_MENU_ENERGY_PER_CYCLE,
                                        formatNumber(slot.getEnergyPerCycle())),
                                gifts ? NewYearI18n.ELF_ELF_MENU_ENERGY_PER_GIFT_HINT : NewYearI18n.ELF_ELF_MENU_ENERGY_PER_CYCLE_HINT,
                                COLUMN_WIDTH
                        ),
                        workMetric(
                                SimulatorI18n.of(gifts ? NewYearI18n.ELF_ELF_MENU_PACKING_TIME : NewYearI18n.ELF_ELF_MENU_WORK_TIME,
                                        formatDuration(slot.getCycleDurationMillis())),
                                gifts ? NewYearI18n.ELF_ELF_MENU_PACKING_TIME_HINT : NewYearI18n.ELF_ELF_MENU_WORK_TIME_HINT,
                                COLUMN_WIDTH
                        )
                );

        if (!gifts) {
            metrics.addChild(workMetric(
                    SimulatorI18n.of(NewYearI18n.ELF_ELF_MENU_DELIVERY_TIME, formatDuration(slot.getDeliveryDurationMillis())),
                    NewYearI18n.ELF_ELF_MENU_DELIVERY_TIME_HINT,
                    COLUMN_WIDTH
            ));
        }

        VerticalLayout description = new VerticalLayout()
                .setSpacing(8)
                .addChild(
                        getTitleElement(NewYearI18n.ELF_ELF_MENU_DESCRIPTION, COLUMN_WIDTH),
                        fitText(section.getElfDescription(), 1, COLUMN_WIDTH, 17).setColor(NewYearMenuTheme.MUTED)
                );

        detailsContent.addChild(new VerticalLayout()
                .setSpacing(12)
                .setPos(new V3(0, TAB_CONTENT_Y))
                .addChild(
                        process,
                        new HorizontalLayout()
                                .setSpacing(GAP)
                                .addChild(
                                        new Container().setSize(new V3(COLUMN_WIDTH, 1)).addChild(metrics),
                                        description
                                )
                ));

        updateDetailsValues();
    }

    private void renderUpgrades(ElfSectionView section, ElfSlotView slot) {
        Container grid = new Container()
                .setSize(new V3(DETAILS_CONTENT_WIDTH, CONTENT_BOTTOM - TAB_CONTENT_Y))
                .setPos(new V3(0, TAB_CONTENT_Y));

        int index = 0;

        for (ElfUpgradeType type : ElfUpgradeType.values()) {
            ElfUpgradeView upgrade = findUpgrade(slot, type);

            if (upgrade == null) {
                continue;
            }

            CarvedRectangle card = createUpgradeCard(section, slot, upgrade);
            card.setPos(new V3((index % 2) * (UPGRADE_CARD_WIDTH + 10), (index / 2) * (UPGRADE_CARD_HEIGHT + 10)));
            grid.addChild(card);
            index++;
        }

        detailsContent.addChild(grid);
    }

    /**
     * Upgrade card: name, current and next value, own purchase button or the maximum state.
     */
    private CarvedRectangle createUpgradeCard(ElfSectionView section, ElfSlotView slot, ElfUpgradeView upgrade) {
        boolean maximum = upgrade.getNextCost() == null || upgrade.getNextValue() == null;
        String current = TextUtil.getLocalizedText(formatUpgradeValue(upgrade.getType(), upgrade.getCurrentValue()));
        String value = maximum
                ? "§a" + current
                : current + " \uE430 §a" + TextUtil.getLocalizedText(formatUpgradeValue(upgrade.getType(), upgrade.getNextValue()));
        double innerWidth = UPGRADE_CARD_WIDTH - 24;

        CarvedRectangle card = new CarvedRectangle()
                .setSize(new V3(UPGRADE_CARD_WIDTH, UPGRADE_CARD_HEIGHT))
                .setCarveSize(2)
                .setColor(NewYearMenuTheme.CARD)
                .addChild(
                        fitText(shortUpgradeName(upgrade.getType()), 1, innerWidth, 17).setColor(NewYearMenuTheme.TITLE).setPos(new V3(12, 10)),
                        fitText(value, 1, innerWidth, 17).setColor(NewYearMenuTheme.MUTED).setPos(new V3(12, 32))
                );

        NewYearTooltips.text(card, upgrade.getDescription() == null ? "" : upgrade.getDescription());

        Button action = new Button(maximum ? NewYearI18n.ELF_ELF_MENU_MAX_REACHED : SimulatorI18n.of(NewYearI18n.ELF_ELF_MENU_UPGRADE_FOR, formatted(upgrade.getNextCost())))
                .setSize(new V3(innerWidth, ACTION_BUTTON_HEIGHT))
                .setPos(new V3(12, UPGRADE_CARD_HEIGHT - 10 - ACTION_BUTTON_HEIGHT))
                .setButtonColorInstant(maximum ? NewYearMenuTheme.NEUTRAL : NewYearMenuTheme.PRIMARY);

        if (maximum) {
            action.setActiveInstant(false);
            NewYearTooltips.text(action, NewYearI18n.ELF_ELF_MENU_MAX_LEVEL_TOOLTIP);
        } else {
            action.registerEvent(ButtonLeftActionEvent.class, event -> {
                selectedUpgradeType = upgrade.getType();
                confirmUpgrade(section, slot, upgrade);
            });
        }

        card.addChild(action);
        return card;
    }

    private void renderPauseButton(ElfSectionView section, ElfSlotView slot) {
        Button pause = fullButton(
                slot.isPaused() ? NewYearI18n.ELF_ELF_MENU_RESUME_WORK : NewYearI18n.ELF_ELF_MENU_PAUSE_WORK,
                PRIMARY_BUTTON,
                PAUSE_HEIGHT
        ).setPos(new V3(0, DETAILS_BOTTOM - PAUSE_HEIGHT));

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

        String message = SimulatorI18n.of(NewYearI18n.ELF_ELF_MENU_UPGRADE_CONFIRM, shownUpgrade.getDisplayName(), formatUpgradeValue(type, shownUpgrade.getCurrentValue()), formatUpgradeValue(type, shownUpgrade.getNextValue()), formatted(shownUpgrade.getNextCost()));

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
        return workMetric(value, description, DETAILS_CONTENT_WIDTH);
    }

    private Text workMetric(String value, String description, double width) {
        Text text = fitText(value, 1, width, 17);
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
            resetActionProgress();
            return;
        }

        if (slot == null || !slot.isOccupied() || slot.getActionType() == null) {
            actionTimerText.setValue(NewYearI18n.ELF_ELF_MENU_PROCESS_WAITING);
            resetActionProgress();
            return;
        }

        if (slot.getActionType() == ElfActionType.TO_WORK) {
            actionTimerText.setValue(NewYearI18n.ELF_ELF_MENU_PROCESS_GOING);
            resetActionProgress();
            return;
        }

        if (slot.getActionType() == ElfActionType.TO_DELIVERY) {
            actionTimerText.setValue(NewYearI18n.ELF_ELF_MENU_PROCESS_DELIVERING);
            resetActionProgress();
            return;
        }

        long remaining = Math.max(0, slot.getActionFinishesAt() - System.currentTimeMillis());
        String action = slot.getActionType() == ElfActionType.DELIVERY ? NewYearI18n.COMMON_DELIVERY : NewYearI18n.ELF_ELF_MENU_WORK;

        actionTimerText.setValue(TextUtil.getLocalizedText(action) + ": §f" + formatClock(remaining));

        long duration = slot.getActionType() == ElfActionType.DELIVERY
                ? slot.getDeliveryDurationMillis()
                : slot.getCycleDurationMillis();
        long finishesAt = slot.getActionFinishesAt();

        if (duration > 0 && finishesAt > 0 && actionProgress.getTimerEnd() != finishesAt) {
            actionProgress.setTimer(finishesAt - duration, finishesAt);
        }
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
        return SimulatorI18n.of(NewYearI18n.ELF_ELF_MENU_SECONDS, formatNumber(milliseconds / 1_000.0));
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

    private void setTextIfChanged(Text text, String value) {
        if (!Objects.equals(text.getOriginalText(), value)) {
            text.setValue(value);
        }
    }

    private enum DetailsTab {
        OVERVIEW,
        UPGRADES,
        SETTINGS
    }

    /**
     * Строка рабочего места: иконка (голова / замок / плюс), «Эльф N» или «Место N», статус цветом, выработка за цикл.
     */
    private final class PlaceRow {

        private final Button button = new Button()
                .setSize(new V3(PLACE_ROW_WIDTH, PLACE_ROW_HEIGHT))
                .setCarveSize(2);

        private final CarvedRectangle iconFrame = new CarvedRectangle()
                .setSize(PLACE_ICON_SIZE)
                .setPos(new V3(4, 4))
                .setCarveSize(2)
                .setColor(AbstractMenu.SURFACE_ICON_BACKDROP)
                .setInteractive(false);

        private final Image head = new Image()
                .setSize(PLACE_HEAD_SIZE)
                .setOriginAndAlign(Relative.CENTER)
                .setInteractive(false)
                .setEnabled(false);

        private final Image lock = new Image(SimulatorTexture.LOCK)
                .setSize(new V3(24, 24))
                .setOriginAndAlign(Relative.CENTER)
                .setInteractive(false)
                .setEnabled(false);

        private final Container plus = new Container()
                .setSize(PLACE_ICON_SIZE)
                .setInteractive(false)
                .addChild(
                        new Rectangle().setSize(new V3(16, 4)).setPos(new V3(12, 18)).setColor(Palette.WHITE),
                        new Rectangle().setSize(new V3(4, 16)).setPos(new V3(18, 12)).setColor(Palette.WHITE)
                );

        private final CarvedRectangle selection = new CarvedRectangle()
                .setSize(new V3(PLACE_ROW_WIDTH, PLACE_ROW_HEIGHT))
                .setCarveSize(2)
                .setColor(NewYearMenuTheme.TITLE.alpha(0.01))
                .setOutlineColor(NewYearMenuTheme.TITLE)
                .setInteractive(false)
                .setEnabled(false);

        private final Text title = new Text().setPos(new V3(54, 7));

        private final Text subtitle = new Text()
                .setScale(0.85)
                .setPos(new V3(54, 27));

        private final Text output = new Text()
                .setScale(0.85)
                .setColor(NewYearMenuTheme.MUTED)
                .setOrigin(Relative.TOP_RIGHT)
                .setPos(new V3(PLACE_ROW_WIDTH - 10, 7));

        private ElfSectionView section;
        private ElfSlotView slot;

        private ButtonColor appliedColor;
        private String appliedTexture;
        private String tooltip = "";

        private PlaceRow() {
            iconFrame.addChild(head, lock, plus);
            button.addChild(iconFrame, title, subtitle, output, selection);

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
            boolean occupied = slot.isOccupied();
            boolean locked = !occupied && !slot.isAvailable() && !donate;

            ButtonColor color = donate && !occupied
                    ? AbstractMenu.FEATURE_BUTTON : selected
                    ? NewYearMenuTheme.PRIMARY : NewYearMenuTheme.NEUTRAL;

            if (!Objects.equals(appliedColor, color)) {
                button.setButtonColorInstant(color);
                appliedColor = color;
            }

            selection.setEnabled(selected);

            String texturePath = occupied ? slot.getSlotTexturePath() : null;

            if (!Objects.equals(appliedTexture, texturePath)) {
                ResourceLocation texture = texturePath == null ? null : SimulatorTexture.resolve(texturePath);

                if (texture != null) {
                    head.setTexture(texture);
                }

                head.setEnabled(texture != null);
                appliedTexture = texturePath;
            }

            lock.setEnabled(locked);
            plus.setEnabled(!occupied && !locked);

            setTextIfChanged(
                    title,
                    SimulatorI18n.of(occupied ? NewYearI18n.ELF_ELF_MENU_ELF_PREFIX : NewYearI18n.ELF_ELF_MENU_SLOT_PREFIX, slot.getIndex() + 1)
            );

            ElfStatus shownStatus = slot.isPaused() ? ElfStatus.PAUSED : slot.getStatus();

            setTextIfChanged(
                    subtitle,
                    occupied
                            ? statusColor(shownStatus) + TextUtil.getLocalizedText(statusName(shownStatus))
                            : donate ? "§d" + TextUtil.getLocalizedText(NewYearI18n.ELF_ELF_MENU_EXTRA_SLOT)
                            : slot.isAvailable() ? "§f" + TextUtil.getLocalizedText(NewYearI18n.COMMON_FREE)
                            : "§7" + TextUtil.getLocalizedText(NewYearI18n.ELF_ELF_MENU_CLOSED)
            );

            setTextIfChanged(
                    output,
                    occupied ? SimulatorI18n.of(NewYearI18n.ELF_ELF_MENU_PER_CYCLE_SUFFIX, formatNumber(slot.getEfficiency())) : ""
            );

            tooltip = TextUtil.getLocalizedText(SimulatorI18n.of(NewYearI18n.ELF_ELF_MENU_SLOT_TOOLTIP,
                    section.getDisplayName(), slot.getIndex() + 1));

            if (donate) {
                tooltip += TextUtil.getLocalizedText(NewYearI18n.ELF_ELF_MENU_SLOT_TOOLTIP_EXTRA);
            }

            if (occupied) {
                tooltip += TextUtil.getLocalizedText(SimulatorI18n.of(NewYearI18n.ELF_ELF_MENU_SLOT_TOOLTIP_STATUS,
                        slot.isPaused() ? NewYearI18n.ELF_ELF_MENU_STATE_PAUSED : statusName(slot.getStatus())));
            } else {
                tooltip += TextUtil.getLocalizedText(slot.isAvailable()
                        ? NewYearI18n.ELF_ELF_MENU_SLOT_TOOLTIP_NOT_HIRED : NewYearI18n.ELF_ELF_MENU_SLOT_TOOLTIP_LOCKED);
            }
        }
    }
}
