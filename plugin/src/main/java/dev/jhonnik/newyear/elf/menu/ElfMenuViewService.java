package dev.jhonnik.newyear.elf.menu;

import dev.jhonnik.newyear.elf.*;
import dev.jhonnik.newyear.elf.config.*;
import dev.jhonnik.newyear.player.NewYearPlayer;
import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.world.SimulatorWorldService;

import java.util.*;

public final class ElfMenuViewService {

    private final ConfigSupplier<ElfConfig> config;
    private final ElfWorkforceService workforceService;
    private final ElfSimulationService simulationService;
    private final ElfStatsService statsService;
    private final SimulatorWorldService worldService;

    public ElfMenuViewService(
            ConfigSupplier<ElfConfig> config,
            SimulatorWorldService worldService,
            ElfWorkforceService workforceService,
            ElfSimulationService simulationService,
            ElfStatsService statsService
    ) {
        this.config = config;
        this.worldService = worldService;
        this.workforceService = workforceService;
        this.simulationService = simulationService;
        this.statsService = statsService;
    }

    public ElfMenuPayload create(
            NewYearPlayer player,
            boolean openMenu,
            boolean actionSuccessful,
            String message
    ) {
        simulationService.process(player, System.currentTimeMillis());

        ElfConfig elfConfig = config.get();
        ElfWorkforceState workforce = player.getElfWorkforce();

        String currency = elfConfig.getCurrencyResourceName();

        List<ElfLocationView> locations = new ArrayList<>();

        for (ElfLocationConfig locationConfig : elfConfig.getLocations()) {
            if (!locationConfig.isEnabled()) {
                continue;
            }

            locations.add(createLocation(player, workforce, locationConfig));
        }

        ElfDonateConfig donate = elfConfig.getDonate();
        List<ElfDonateProduct> donateProducts = List.of(
                donateProduct(player, donate.getOfflineWorkPerkId(), ElfDonateProduct.Role.OFFLINE_WORK),
                donateProduct(player, donate.getTirelessPerkId(), ElfDonateProduct.Role.TIRELESS),
                donateProduct(player, donate.getExtraEnergyPerkId(), ElfDonateProduct.Role.EXTRA_ENERGY),
                donateProduct(player, donate.getFastEnergyRecoveryPerkId(), ElfDonateProduct.Role.FAST_ENERGY_RECOVERY),
                donateProduct(player, donate.getExtraSlotPerkId(), ElfDonateProduct.Role.EXTRA_SLOT)
        );

        return new ElfMenuPayload(
                openMenu,
                actionSuccessful,
                message,
                elfConfig.getMenu().getBackgroundPath(),
                currency,
                player.requireResource(currency).getValue(),
                Math.floor(workforce.getEnergy()),
                workforceService.getMaximumEnergy(player),
                workforceService.getEnergyRegenerationPerMinute(player),
                workforce.isEnergyLocked(),
                elfConfig.getEnergy().getRestartThreshold(),
                locations,
                donateProducts,
                null,
                null,
                -1
        );
    }

    private ElfLocationView createLocation(
            NewYearPlayer player,
            ElfWorkforceState workforce,
            ElfLocationConfig locationConfig
    ) {
        ElfLocationState location = workforce.getLocation(locationConfig.getWorldId());

        List<ElfSectionView> sections = new ArrayList<>();

        for (Map.Entry<ElfSection, ElfSectionConfig> entry : locationConfig.getSections().entrySet()) {
            ElfSection section = entry.getKey();
            ElfSectionConfig sectionConfig = entry.getValue();

            if (section == null || sectionConfig == null || !sectionConfig.isEnabled()) {
                continue;
            }

            sections.add(createSection(player, location, section, sectionConfig));
        }

        sections.sort(Comparator.comparingInt(section -> section.getSection().ordinal()));
        String displayName = worldService.requireWorld(locationConfig.getWorldId()).getDisplayName();

        return new ElfLocationView(
                locationConfig.getWorldId(),
                displayName,
                workforceService.isLocationAvailable(player, locationConfig),
                sections
        );
    }

    private ElfSectionView createSection(
            NewYearPlayer player,
            ElfLocationState location,
            ElfSection section,
            ElfSectionConfig sectionConfig
    ) {
        List<ElfSlotView> slots = new ArrayList<>();

        for (ElfSlotState slot : location.getSlots(section)) {
            slots.add(createSlot(player, slot, section, sectionConfig));
        }

        slots.sort(Comparator.comparingInt(ElfSlotView::getIndex));

        return new ElfSectionView(
                section,
                sectionConfig.getDisplayName(),
                sectionConfig.getElfDisplayName(),
                sectionConfig.getElfDescription(),
                sectionConfig.getResourceLevel(),
                slots
        );
    }

    private ElfSlotView createSlot(
            NewYearPlayer player,
            ElfSlotState slot,
            ElfSection section,
            ElfSectionConfig sectionConfig
    ) {
        ElfSlotType slotType = sectionConfig.isRegularSlot(slot.getIndex()) ? ElfSlotType.REGULAR : ElfSlotType.DONATE;

        boolean available = workforceService.isSlotAvailable(player, slot, sectionConfig);

        BigNumber slotCost = getSlotPurchaseCost(slot, sectionConfig);

        BigNumber elfCost = getElfPurchaseCost(player, slot, sectionConfig);

        ElfSlotConfig visual = sectionConfig.requireSlot(slot.getIndex());

        ElfState elf = slot.getElf();

        if (elf == null) {
            return new ElfSlotView(
                    slot.getIndex(),
                    slotType,
                    slot.isPurchased(),
                    available,
                    false,
                    slotCost,
                    elfCost,
                    null,
                    Map.of(),
                    BigNumber.ZERO,
                    available ? ElfStatus.IDLE : ElfStatus.UNAVAILABLE,
                    false,
                    null,
                    0,
                    0,
                    0,
                    0,
                    0,
                    0,
                    0,
                    List.of(),
                    visual.getMapX(),
                    visual.getMapY(),
                    visual.getSlotTexturePath(),
                    null
            );
        }

        ElfStats stats = statsService.resolve(player, elf, section, sectionConfig);

        ElfActionState action = elf.getAction();

        ElfActionType actionType = action == null ? null : action.getType();

        long actionStartedAt = action == null ? 0 : action.getStartedAt();

        long actionFinishesAt = action == null ? 0 : action.getFinishesAt();

        ElfStatus status = workforceService.resolveStatus(player, slot, elf, section, sectionConfig);

        return new ElfSlotView(
                slot.getIndex(),
                slotType,
                slot.isPurchased(),
                available,
                true,
                slotCost,
                elfCost,
                elf.getId(),
                copyStoredResources(elf),
                elf.getStoredAmount(),
                status,
                elf.isPaused(),
                actionType,
                actionStartedAt,
                actionFinishesAt,
                stats.efficiency(),
                stats.capacity(),
                stats.cycleDurationMillis(),
                stats.deliveryDurationMillis(),
                player.hasPerk(config.get().getDonate().getTirelessPerkId()) ? 0 : stats.energyPerCycle(),
                createUpgrades(elf, sectionConfig),
                visual.getMapX(),
                visual.getMapY(),
                visual.getSlotTexturePath(),
                elf.getGiftSettings().copy()
        );
    }

    private Map<String, BigNumber> copyStoredResources(ElfState elf) {
        Map<String, BigNumber> result = new LinkedHashMap<>();

        for (Map.Entry<String, BigNumber> entry : elf.getStoredResources().entrySet()) {
            BigNumber amount = entry.getValue();

            if (amount == null || !amount.greaterThan(BigNumber.ZERO)) {
                continue;
            }

            result.put(entry.getKey(), amount);
        }

        return result;
    }

    private List<ElfUpgradeView> createUpgrades(ElfState elf, ElfSectionConfig sectionConfig) {
        List<ElfUpgradeView> result = new ArrayList<>();

        for (ElfUpgradeType type : sectionConfig.getUpgrades().keySet()) {
            ElfUpgradeConfig upgradeConfig = sectionConfig.requireUpgrade(type);

            int currentLevel = elf.getUpgradeLevel(type);

            int maximumLevel = upgradeConfig.getLevels().stream()
                    .mapToInt(ElfUpgradeLevelConfig::getLevel)
                    .max()
                    .orElse(0);

            ElfUpgradeLevelConfig next = upgradeConfig.getNextLevel(currentLevel).orElse(null);

            result.add(
                    new ElfUpgradeView(
                            type,
                            upgradeConfig.getDisplayName(),
                            upgradeConfig.getDescription(),
                            currentLevel,
                            maximumLevel,
                            getCurrentUpgradeValue(elf, sectionConfig, type),
                            next == null ? null : next.getValue(),
                            next == null ? null : next.getCost()
                    )
            );
        }

        return result;
    }

    private double getCurrentUpgradeValue(ElfState elf, ElfSectionConfig sectionConfig, ElfUpgradeType type) {
        int level = elf.getUpgradeLevel(type);

        if (level > 0) {
            return sectionConfig
                    .requireUpgrade(type)
                    .getLevel(level)
                    .orElseThrow(() ->
                            new IllegalStateException(
                                    "Elf upgrade level is missing: type="
                                            + type
                                            + ", level="
                                            + level
                            )
                    )
                    .getValue();
        }

        return switch (type) {
            case ENERGY_EFFICIENCY -> sectionConfig.getEnergyPerCycle();
            case EFFICIENCY -> sectionConfig.getInitialEfficiency();
            case CAPACITY -> sectionConfig.getInitialCapacity();
            case SPEED -> sectionConfig.getInitialCycleDuration().toMillis() / 1_000.0;
            case DELIVERY_SPEED -> sectionConfig.getInitialDeliveryDuration().toMillis() / 1_000.0;
            default -> throw new IllegalStateException("Unknown elf upgrade type: " + type);
        };
    }

    private BigNumber getSlotPurchaseCost(ElfSlotState slot, ElfSectionConfig sectionConfig) {
        int index = slot.getIndex();

        if (!sectionConfig.isRegularSlot(index) || slot.isPurchased()) {
            return null;
        }

        return sectionConfig.requireSlotPurchaseCost(index);
    }

    private BigNumber getElfPurchaseCost(NewYearPlayer player, ElfSlotState slot, ElfSectionConfig sectionConfig) {
        int index = slot.getIndex();

        if (slot.isOccupied() || !workforceService.isSlotAvailable(player, slot, sectionConfig)) {
            return null;
        }

        return sectionConfig.requireElfPurchaseCost(index);
    }

    private static ElfDonateProduct donateProduct(NewYearPlayer player, String productId, ElfDonateProduct.Role role) {
        return new ElfDonateProduct(productId, role, player.hasPerk(productId));
    }
}
