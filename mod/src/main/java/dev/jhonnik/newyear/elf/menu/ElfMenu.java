package dev.jhonnik.newyear.elf.menu;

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
    private final Text balanceText = new Text("Снежинки: 0");
    private final Text workingCountText = new Text("Работают: 0")
            .setScale(0.85)
            .setColor(Palette.GREEN);
    private final Text energyDemandText = new Text("Расход: до 0 энергии/мин")
            .setScale(0.85)
            .setColor(NewYearMenuTheme.MUTED);
    private final Text energyText = new Text("Общая энергия: 0 / 0")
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
                "Текущее действие эльфа и оставшееся время до его завершения."
        );

        NewYearTooltips.text(
                balanceText,
                "Снежинки\n§7Используются для открытия мест, найма и улучшения эльфов."
        );
        NewYearTooltips.text(
                workingCountText,
                "Работающие эльфы\n§7Количество эльфов, участвующих в работе."
        );
        NewYearTooltips.text(
                energyDemandText,
                "Расход энергии\n§7Расчетный расход при непрерывной работе эльфов."
        );
        NewYearTooltips.text(
                energyText,
                "Общая энергия\n§7Запас энергии, который расходуют работающие эльфы."
        );
        NewYearTooltips.text(
                energyStateText,
                "Восстановление энергии\n§7Показывает восстановление или условие возобновления работы."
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

        setHeader("Управление эльфами");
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
                    donateButtonName(productId) + "\n§7" + donateButtonDescription(productId)
            );

            CompoundDisplay icon = new CompoundDisplay()
                    .setSize(new V3(32, 32))
                    .setPos(new V3(
                            8,
                            (DONATE_BUTTON_HEIGHT - 28) / 2.0
                    ));

            Text price = new Text("Загрузка...")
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
                                    price.setValue("Недоступно");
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
                return "Офлайн-работа эльфов";
            case "extra-energy":
                return "Больше энергии";
            case "fast-energy-recovery":
                return "Быстрое восстановление энергии";
            default:
                throw new IllegalArgumentException(
                        "Unknown elf donate product: " + productId
                );
        }
    }

    private String donateButtonDescription(String productId) {
        switch (productId) {
            case "offline-elf-income":
                return "Эльфы работают без вас с половиной обычной скорости." + "\nПри входе вы получите отчет о добыче.";
            case "extra-energy":
                return "Удваивает максимальную энергию эльфов" + "\nс учетом обычных улучшений.";
            case "fast-energy-recovery":
                return "Удваивает скорость восстановления энергии" + "\nс учетом обычных улучшений.";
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

        energyText.setValue("Общая энергия: §f" + formatNumber(energy) + "§7 / §f" + formatNumber(maximum));
        updateEnergyBarProgress();

        if (payload.isEnergyLocked()) {
            energyBarProgress.setColor(Palette.RED);
            energyStateText
                    .setValue("Работа возобновится при " + formatNumber(payload.getRestartThreshold()) + " энергии")
                    .setColor(Palette.RED);
        } else {
            energyBarProgress.setColor(Palette.GREEN);
            energyStateText
                    .setValue("+" + formatNumber(payload.getRegenerationPerMinute()) + " энергии в минуту")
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

        workingCountText.setValue("Работают: " + workingCount);
        energyDemandText.setValue("Расход: до " + formatNumber(energyDemandPerMinute) + " энергии/мин");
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
            locationTabs.addChild(new Text("Нет настроенных локаций").setColor(Palette.RED));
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
                    location.getDisplayName() + (location.isAvailable()
                            ? "\n§7Открыть рабочие места этой локации."
                            : "\n§cЛокация пока недоступна.")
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
                        new Text("Локация недоступна")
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
        String heading = section.getDisplayName().toUpperCase();
        String resource = sectionResource(section.getSection());

        VerticalLayout text = new VerticalLayout()
                .setSpacing(3)
                .setPos(new V3(12, 7))
                .addChild(
                        fitText(heading, 1, 228, 17)
                                .setFont(Font.MINECRAFT_FIVE)
                                .setColor(NewYearMenuTheme.TITLE),
                        fitText(resource + " · " + section.getResourceLevel() + " ур.", 0.8, 228, 15)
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
                            section.getDisplayName() + "  Место " + (slot.getIndex() + 1),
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
                    "Статус: " + statusColor(status) + statusName(status)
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
                sectionTitle("Рабочее место", 0),
                simplePreview("Выберите место", "Нажмите на рабочее место в левой панели.")
        );
    }

    private void renderLockedSlot(ElfSectionView section, ElfSlotView slot) {
        detailsContent.addChild(
                simplePreview(
                        slot.getType() == ElfSlotType.DONATE ? "Дополнительное место" : "Место закрыто",
                        section.getElfDisplayName()
                )
        );

        if (slot.getType() == ElfSlotType.DONATE) {
            detailsContent.addChild(
                    fitText(
                            "Покупка открывает дополнительное место в каждой секции каждой локации. Эльфа нужно нанять отдельно.",
                            1, DETAILS_CONTENT_WIDTH, 18
                    )
                            .setColor(NewYearMenuTheme.MUTED)
                            .setPos(new V3(0, 170))
            );

            Button purchase = fullButton("Купить дополнительные места", NewYearMenuTheme.PRIMARY, 36);

            NewYearTooltips.text(
                    purchase,
                    "Дополнительные места\n§7Открывает место в каждой секции каждой локации." + "\n§7Эльфа нужно нанять отдельно."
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
                    fitText("Сначала откройте предыдущее рабочее место.", 1, DETAILS_CONTENT_WIDTH, 18)
                            .setColor(NewYearMenuTheme.MUTED)
                            .setPos(new V3(0, 170))
            );
            return;
        }

        VerticalLayout explanation = new VerticalLayout()
                .setSpacing(18)
                .setPos(new V3(0, 170))
                .addChild(
                        fitText("После открытия здесь можно будет нанять эльфа.", 1, DETAILS_CONTENT_WIDTH, 18)
                                .setColor(NewYearMenuTheme.MUTED)
                );

        Button purchase = fullButton("Открыть за " + formatted(cost), NewYearMenuTheme.PRIMARY, 36);

        NewYearTooltips.text(
                purchase,
                "Открыть рабочее место\n§7Стоимость: §f" + formatted(cost)
        );

        purchase.registerEvent(
                ButtonLeftActionEvent.class,
                event -> confirmPurchase(
                        ElfMenuAction.PURCHASE_SLOT,
                        section,
                        slot,
                        cost,
                        "Открыть рабочее место"
                )
        );

        explanation.addChild(purchase);
        detailsContent.addChild(explanation);
    }

    private void renderFreeSlot(ElfSectionView section, ElfSlotView slot) {
        detailsContent.addChild(
                simplePreview("Свободное место", section.getElfDisplayName())
        );

        VerticalLayout information = new VerticalLayout()
                .setSpacing(12)
                .setPos(new V3(0, 160))
                .addChild(
                        sectionTitle("Описание"),
                        fitText(section.getElfDescription(), 1, DETAILS_CONTENT_WIDTH, 18)
                                .setColor(NewYearMenuTheme.MUTED)
                );

        BigNumber cost = slot.getElfPurchaseCost();

        if (cost != null) {
            Button hire = fullButton("Нанять за " + formatted(cost), NewYearMenuTheme.PRIMARY, 36);
            hire.registerEvent(
                    ButtonLeftActionEvent.class,
                    event -> confirmPurchase(ElfMenuAction.PURCHASE_ELF, section, slot, cost, "Нанять эльфа")
            );
            information.addChild(hire);
        }

        detailsContent.addChild(information);
    }

    private void renderElf(ElfSectionView section, ElfSlotView slot) {
        ElfStatus displayStatus = slot.isPaused() ? ElfStatus.PAUSED : slot.getStatus();

        Text statusText = new Text("Статус: " + statusColor(displayStatus) + statusName(displayStatus))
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
                                sectionResource(section.getSection()) + " " + section.getResourceLevel() + " ур.",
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

        Button overview = new Button("Обзор")
                .setSize(new V3(width, 34))
                .setPos(new V3(0, 150))
                .setButtonColorInstant(detailsTab == DetailsTab.OVERVIEW ? NewYearMenuTheme.PRIMARY : NewYearMenuTheme.NEUTRAL);

        Button upgrades = new Button("Улучшения")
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
            Button settings = new Button("Настройки")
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
        content.addChild(sectionTitle("Выбор игрушек"));

        Button rarityOrder = new Button(settings.isRareFirst() ? "Сначала более редкие" : "Сначала менее редкие")
                .setSize(new V3(DETAILS_CONTENT_WIDTH, 32)).setPos(new V3(0, 26));
        rarityOrder.setTooltip("Сначала выбирается редкость, затем бонус игрушки внутри этой редкости.");
        rarityOrder.registerEvent(ButtonLeftActionEvent.class, event -> {
            ElfGiftSettings next = settings.copy();
            next.setRareFirst(!next.isRareFirst());
            sendGiftSettings(section, slot, next);
        });

        Button bonusOrder = new Button(settings.isBestBonusFirst() ? "Сначала больший бонус" : "Сначала меньший бонус")
                .setSize(new V3(DETAILS_CONTENT_WIDTH, 32)).setPos(new V3(0, 64));
        bonusOrder.setTooltip("Бонус к цене подарка рассчитывается по весу и состоянию игрушки.");
        bonusOrder.registerEvent(ButtonLeftActionEvent.class, event -> {
            ElfGiftSettings next = settings.copy();
            next.setBestBonusFirst(!next.isBestBonusFirst());
            sendGiftSettings(section, slot, next);
        });
        content.addChild(rarityOrder, bonusOrder, sectionTitle("Разрешенные редкости", 106));

        double width = (DETAILS_CONTENT_WIDTH - 8) / 2;
        Rarity[] rarities = Rarity.values();
        for (int index = 0; index < rarities.length; index++) {
            Rarity rarity = rarities[index];
            boolean allowed = settings.getAllowedRarities().contains(rarity);
            Button button = new Button((allowed ? "✓ " : "✕ ") + rarity.getDisplayName())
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
        content.addChild(fitText("Изменения - со следующей партии. Если все редкости выключены, эльф ждет.",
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
                            sectionTitle("Упаковка подарков"),
                            actionTimerText,
                            detailsCargoText = workMetric(cargoText(section, slot),
                                    "Подарки текущего цикла. Результат сохраняется до успешной выдачи."),
                            workMetric("За цикл: §f" + formatNumber(slot.getEfficiency()),
                                    "На каждый подарок расходуются одна игрушка и одна бумага одинаковой редкости."),
                            workMetric("Энергия за подарок: §f" + formatNumber(slot.getEnergyPerCycle()),
                                    "Расход общей энергии за каждый упакованный подарок."),
                            workMetric("Упаковка: §f" + formatDuration(slot.getCycleDurationMillis()),
                                    "Время упаковки одной партии подарков."),
                            sectionTitle("Описание"),
                            fitText(section.getElfDescription(), 1, DETAILS_CONTENT_WIDTH, 17)
                                    .setColor(NewYearMenuTheme.MUTED)
                    ));
            return;
        }
        VerticalLayout information = new VerticalLayout()
                .setSpacing(6)
                .setPos(new V3(0, 198))
                .addChild(
                        sectionTitle("Работа"),
                        actionTimerText,
                        detailsCargoText = workMetric(
                                cargoText(section, slot),
                                "Накопленные ресурсы и максимальная вместимость груза эльфа."
                        ),
                        workMetric(
                                "За цикл: §f" + formatNumber(slot.getEfficiency()),
                                "Количество ресурсов за один рабочий цикл. Ограничено свободным местом в грузе."
                        ),
                        workMetric(
                                "Энергия: §f" + formatNumber(slot.getEnergyPerCycle()),
                                "Расход общей энергии на один рабочий цикл этого эльфа."
                        ),
                        workMetric(
                                "Работа: §f" + formatDuration(slot.getCycleDurationMillis()),
                                "Время выполнения одного рабочего цикла."
                        ),
                        workMetric(
                                "Доставка: §f" + formatDuration(slot.getDeliveryDurationMillis()),
                                "Длительность сдачи ресурсов. Время перемещения учитывается отдельно."
                        ),
                        sectionTitle("Описание"),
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
            Button maximum = fullButton("Достигнут максимум", NewYearMenuTheme.NEUTRAL, 32)
                    .setPos(new V3(0, 438));

            NewYearTooltips.text(
                    maximum,
                    "Максимальный уровень\n§7Все уровни этого улучшения уже приобретены."
            );

            maximum.setActiveInstant(false);
            detailsContent.addChild(maximum);
            return;
        }

        Button purchase = fullButton("Улучшить за " + formatted(selected.getNextCost()), NewYearMenuTheme.PRIMARY, 32)
                .setPos(new V3(0, 438));

        purchase.registerEvent(
                ButtonLeftActionEvent.class,
                event -> confirmUpgrade(section, slot, selected)
        );

        detailsContent.addChild(purchase);
    }

    private Button createUpgradeRow(ElfUpgradeView upgrade) {
        boolean selected = selectedUpgradeType == upgrade.getType();

        String current = formatUpgradeValue(upgrade.getType(), upgrade.getCurrentValue());

        String value = upgrade.getNextValue() == null
                ? current + " · MAX"
                : current + "  →  §a" + formatUpgradeValue(upgrade.getType(), upgrade.getNextValue());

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
                slot.isPaused() ? "Продолжить работу" : "Приостановить работу",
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
            message = "Нанять §a«" + section.getElfDisplayName() + "» §rза \uE3C5 " + costText + "?";
        } else {
            message = heading + "?\n" + "Здесь можно будет нанять §a«" + section.getElfDisplayName() + "» §rза \uE3C5 " + costText + "?";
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

        String message = "Улучшить «" + shownUpgrade.getDisplayName() + "»?\n" + formatUpgradeValue(type, shownUpgrade.getCurrentValue()) + " → " + formatUpgradeValue(type, shownUpgrade.getNextValue()) + "\nЦена \uE3C5 " + formatted(shownUpgrade.getNextCost());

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
            actionTimerText.setValue("Процесс: §eосвободите место для подарков");
            return;
        }

        if (slot == null || !slot.isOccupied() || slot.getActionType() == null) {
            actionTimerText.setValue("Процесс: §7ожидание");
            return;
        }

        if (slot.getActionType() == ElfActionType.TO_WORK) {
            actionTimerText.setValue("Процесс: §fидет к ресурсу");
            return;
        }

        if (slot.getActionType() == ElfActionType.TO_DELIVERY) {
            actionTimerText.setValue("Процесс: §fидет сдавать ресурсы");
            return;
        }

        long remaining = Math.max(0, slot.getActionFinishesAt() - System.currentTimeMillis());
        String action = slot.getActionType() == ElfActionType.DELIVERY ? "Доставка" : "Работа";

        actionTimerText.setValue(action + ": §f" + formatClock(remaining));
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
            return "Улучшение";
        }

        switch (type) {
            case ENERGY_EFFICIENCY:
                return "Энергоэффективность";
            case EFFICIENCY:
                return "Эффективность";
            case SPEED:
                return "Скорость работы";
            case CAPACITY:
                return "Вместимость";
            case DELIVERY_SPEED:
                return "Доставка";
            default:
                return type.name();
        }
    }

    private String sectionResource(ElfSection section) {
        switch (section) {
            case WOOD:
                return "Древесина";
            case FLOWERS:
                return "Цветы";
            case GIFTS:
                return "Подарки";
            default:
                return section.name();
        }
    }

    private String cargoText(ElfSectionView section, ElfSlotView slot) {
        if (section != null && section.getSection() == ElfSection.GIFTS) {
            return "В упаковке / ожидают выдачи: §f" + formatted(slot.getStoredAmount());
        }
        return "Груз: §f" + formatted(slot.getStoredAmount()) + "§7 / §f" + formatNumber(slot.getCapacity());
    }

    private String statusName(ElfStatus status) {
        if (status == null) {
            return "неизвестно";
        }

        switch (status) {
            case IDLE:
                return "Готов к работе";
            case WORKING:
                return "Работает";
            case DELIVERING:
                return "Доставляет ресурсы";
            case WAITING_FOR_MATERIALS:
                return "Нет игрушек или бумаги";
            case INVENTORY_FULL:
                return "Нет места для подарков";
            case WAITING_FOR_ENERGY:
                return "Ожидает энергию";
            case PAUSED:
                return "Работа приостановлена";
            case MOVING_TO_WORK:
                return "идет к ресурсу";
            case MOVING_TO_DELIVERY:
                return "идет сдавать ресурсы";
            case UNAVAILABLE:
                return "Недоступен";
            default:
                return "Неизвестно";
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
            return formatNumber(value) + " с";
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
        return formatNumber(milliseconds / 1_000.0) + " с";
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
                    (slot.isOccupied() ? "Эльф " : "Место ") + (slot.getIndex() + 1)
            );

            setTextIfChanged(
                    subtitle,
                    slot.isOccupied()
                            ? formatNumber(slot.getEfficiency()) + " / цикл"
                            : slot.isAvailable() ? "Свободно" : "Закрыто"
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

            tooltip = section.getDisplayName() + "\n§7Рабочее место " + (slot.getIndex() + 1);

            if (donate) {
                tooltip += "\n§dДополнительное место";
            }

            if (slot.isOccupied()) {
                tooltip += "\n§7Статус: §f" + (slot.isPaused() ? "Работа приостановлена" : statusName(slot.getStatus()));
            } else {
                tooltip += slot.isAvailable() ? "\n§7Эльф не нанят" : "\n§7Место закрыто";
            }
        }
    }

    private void setTextIfChanged(Text text, String value) {
        if (!Objects.equals(text.getOriginalText(), value)) {
            text.setValue(value);
        }
    }
}
