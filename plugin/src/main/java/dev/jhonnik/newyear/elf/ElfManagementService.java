package dev.jhonnik.newyear.elf;

import dev.jhonnik.newyear.elf.config.ElfConfig;
import dev.jhonnik.newyear.elf.config.ElfLocationConfig;
import dev.jhonnik.newyear.elf.config.ElfSectionConfig;
import dev.jhonnik.newyear.elf.config.ElfUpgradeConfig;
import dev.jhonnik.newyear.elf.config.ElfUpgradeLevelConfig;
import dev.jhonnik.newyear.player.NewYearPlayer;
import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.number.BigNumber;

public final class ElfManagementService {

    private final ConfigSupplier<ElfConfig> config;
    private final ElfWorkforceService workforceService;
    private final ElfSimulationService simulationService;

    public ElfManagementService(
            ConfigSupplier<ElfConfig> config,
            ElfWorkforceService workforceService,
            ElfSimulationService simulationService
    ) {
        this.config = config;
        this.workforceService = workforceService;
        this.simulationService = simulationService;
    }

    public ElfOperationResult purchaseSlot(
            NewYearPlayer player,
            String worldId,
            ElfSection section,
            int slotIndex
    ) {
        updatePlayer(player);

        ElfLocationConfig location = findLocation(player, worldId);

        if (location == null) {
            return failure(ElfOperationStatus.LOCATION_UNAVAILABLE, player);
        }

        ElfSectionConfig sectionConfig = findSection(location, section);

        if (sectionConfig == null) {
            return failure(ElfOperationStatus.SECTION_UNAVAILABLE, player);
        }

        ElfSlotState slot = workforceService.findSlot(player, worldId, section, slotIndex).orElse(null);

        if (slot == null) {
            return failure(ElfOperationStatus.SLOT_NOT_FOUND, player);
        }

        if (!sectionConfig.isRegularSlot(slotIndex)) {
            return failure(ElfOperationStatus.SLOT_REQUIRES_DONATE, player
            );
        }

        if (slot.isPurchased()) {
            return failure(ElfOperationStatus.SLOT_ALREADY_PURCHASED, player);
        }

        if (slotIndex > 0) {
            ElfSlotState previous = workforceService.findSlot(
                    player,
                    worldId,
                    section,
                    slotIndex - 1
            ).orElse(null);

            if (previous == null || !previous.isPurchased()) {
                return failure(ElfOperationStatus.PREVIOUS_SLOT_LOCKED, player);
            }
        }

        BigNumber cost = sectionConfig.requireSlotPurchaseCost(slotIndex);

        if (!tryPay(player, cost)) {
            return failure(ElfOperationStatus.NOT_ENOUGH_CURRENCY, player);
        }

        slot.setPurchased(true);
        return success(player);
    }

    public ElfOperationResult purchaseElf(
            NewYearPlayer player,
            String worldId,
            ElfSection section,
            int slotIndex
    ) {
        updatePlayer(player);

        ElfLocationConfig location = findLocation(player, worldId);

        if (location == null) {
            return failure(ElfOperationStatus.LOCATION_UNAVAILABLE, player);
        }

        ElfSectionConfig sectionConfig = findSection(location, section);

        if (sectionConfig == null) {
            return failure(ElfOperationStatus.SECTION_UNAVAILABLE, player);
        }

        ElfSlotState slot = workforceService.findSlot(player, worldId, section, slotIndex).orElse(null);

        if (slot == null) {
            return failure(ElfOperationStatus.SLOT_NOT_FOUND, player);
        }

        if (!workforceService.isSlotAvailable(player, slot, sectionConfig)) {
            ElfOperationStatus status = sectionConfig.isRegularSlot(slotIndex)
                    ? ElfOperationStatus.SLOT_UNAVAILABLE
                    : ElfOperationStatus.SLOT_REQUIRES_DONATE;

            return failure(status, player);
        }

        if (slot.isOccupied()) {
            return failure(ElfOperationStatus.ELF_ALREADY_PRESENT, player);
        }

        BigNumber cost = sectionConfig.requireElfPurchaseCost(slotIndex);

        if (!tryPay(player, cost)) {
            return failure(ElfOperationStatus.NOT_ENOUGH_CURRENCY, player);
        }

        ElfState elf = new ElfState();
        slot.setElf(elf);

        return success(player);
    }

    public ElfOperationResult upgradeElf(
            NewYearPlayer player,
            String worldId,
            ElfSection section,
            int slotIndex,
            ElfUpgradeType type
    ) {
        updatePlayer(player);

        if (type == null) {
            return failure(ElfOperationStatus.INVALID_REQUEST, player);
        }

        ElfLocationConfig location = findLocation(player, worldId);

        if (location == null) {
            return failure(ElfOperationStatus.LOCATION_UNAVAILABLE, player);
        }

        ElfSectionConfig sectionConfig = findSection(location, section);

        if (sectionConfig == null) {
            return failure(ElfOperationStatus.SECTION_UNAVAILABLE, player);
        }

        ElfSlotState slot = workforceService
                .findSlot(player, worldId, section, slotIndex)
                .orElse(null);

        if (slot == null) {
            return failure(ElfOperationStatus.SLOT_NOT_FOUND, player);
        }

        if (!workforceService.isSlotAvailable(player, slot, sectionConfig)) {
            ElfOperationStatus status = sectionConfig.isRegularSlot(slotIndex)
                    ? ElfOperationStatus.SLOT_UNAVAILABLE
                    : ElfOperationStatus.SLOT_REQUIRES_DONATE;

            return failure(status, player);
        }

        ElfState elf = slot.getElf();

        if (elf == null) {
            return failure(ElfOperationStatus.ELF_NOT_FOUND, player);
        }

        ElfUpgradeConfig upgrade = sectionConfig.getUpgrades().get(type);
        if (upgrade == null) {
            return failure(ElfOperationStatus.INVALID_REQUEST, player);
        }

        int currentLevel = elf.getUpgradeLevel(type);

        ElfUpgradeLevelConfig next = upgrade.getNextLevel(currentLevel).orElse(null);

        if (next == null) {
            return failure(ElfOperationStatus.UPGRADE_MAX_LEVEL, player);
        }

        if (!tryPay(player, next.getCost())) {
            return failure(ElfOperationStatus.NOT_ENOUGH_CURRENCY, player);
        }

        elf.setUpgradeLevel(type, next.getLevel());

        return success(player);
    }

    public ElfOperationResult setPaused(
            NewYearPlayer player,
            String worldId,
            ElfSection section,
            int slotIndex,
            boolean paused
    ) {
        updatePlayer(player);

        ElfLocationConfig location = findLocation(player, worldId);

        if (location == null) {
            return failure(ElfOperationStatus.LOCATION_UNAVAILABLE, player);
        }

        ElfSectionConfig sectionConfig = findSection(location, section);

        if (sectionConfig == null) {
            return failure(ElfOperationStatus.SECTION_UNAVAILABLE, player);
        }

        ElfSlotState slot = workforceService.findSlot(player, worldId, section, slotIndex).orElse(null);

        if (slot == null) {
            return failure(ElfOperationStatus.SLOT_NOT_FOUND, player);
        }

        if (!workforceService.isSlotAvailable(player, slot, sectionConfig)) {
            return failure(ElfOperationStatus.SLOT_UNAVAILABLE, player);
        }

        ElfState elf = slot.getElf();

        if (elf == null) {
            return failure(ElfOperationStatus.ELF_NOT_FOUND, player);
        }

        elf.setPaused(paused);

        simulationService.process(player, System.currentTimeMillis());

        return success(player);
    }

    public ElfOperationResult setGiftSettings(NewYearPlayer player, String worldId, ElfSection section,
                                              int slotIndex, ElfGiftSettings settings) {
        if (section != ElfSection.GIFTS || settings == null) {
            return failure(ElfOperationStatus.INVALID_REQUEST, player);
        }
        ElfLocationConfig location = findLocation(player, worldId);
        if (location == null) {
            return failure(ElfOperationStatus.LOCATION_UNAVAILABLE, player);
        }
        ElfSectionConfig sectionConfig = findSection(location, section);
        if (sectionConfig == null) {
            return failure(ElfOperationStatus.SECTION_UNAVAILABLE, player);
        }
        ElfSlotState slot = workforceService.findSlot(player, worldId, section, slotIndex).orElse(null);
        if (slot == null) {
            return failure(ElfOperationStatus.SLOT_NOT_FOUND, player);
        }
        if (!workforceService.isSlotAvailable(player, slot, sectionConfig)) {
            return failure(ElfOperationStatus.SLOT_UNAVAILABLE, player);
        }
        if (slot.getElf() == null) {
            return failure(ElfOperationStatus.ELF_NOT_FOUND, player);
        }
        slot.getElf().setGiftSettings(settings.copy());
        simulationService.process(player, System.currentTimeMillis());
        return success(player);
    }

    private ElfLocationConfig findLocation(NewYearPlayer player, String worldId) {
        if (player == null || worldId == null || worldId.isBlank()) {
            return null;
        }

        ElfLocationConfig location = config
                .get()
                .getLocation(worldId)
                .orElse(null);

        if (!workforceService.isLocationAvailable(player, location)) {
            return null;
        }

        return location;
    }

    private ElfSectionConfig findSection(ElfLocationConfig location, ElfSection section) {
        if (location == null || section == null) {
            return null;
        }

        ElfSectionConfig result = location.getSections().get(section);

        return result != null && result.isEnabled() ? result : null;
    }

    private BigNumber getBalance(NewYearPlayer player) {
        return player.requireResource(config.get().getCurrencyResourceName()).getValue();
    }

    private boolean tryPay(NewYearPlayer player, BigNumber cost) {
        if (cost == null || cost.lessThan(BigNumber.ZERO)) {
            throw new IllegalStateException("Invalid elf operation cost");
        }

        if (getBalance(player).lessThan(cost)) {
            return false;
        }

        player.subtractResource(config.get().getCurrencyResourceName(), cost);

        return true;
    }

    private ElfOperationResult success(NewYearPlayer player) {
        return ElfOperationResult.of(ElfOperationStatus.SUCCESS, getBalance(player));
    }

    private ElfOperationResult failure(ElfOperationStatus status, NewYearPlayer player) {
        return ElfOperationResult.of(status, getBalance(player));
    }

    private void updatePlayer(NewYearPlayer player) {
        simulationService.process(player, System.currentTimeMillis());
    }
}
