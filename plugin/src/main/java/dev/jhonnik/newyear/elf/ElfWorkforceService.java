package dev.jhonnik.newyear.elf;

import dev.jhonnik.newyear.NewYearStat;
import dev.jhonnik.newyear.elf.config.*;
import dev.jhonnik.newyear.flower.Flower;
import dev.jhonnik.newyear.flower.FlowerService;
import dev.jhonnik.newyear.level.LevelledGameObject;
import dev.jhonnik.newyear.player.NewYearPlayer;
import dev.jhonnik.newyear.stat.NewYearStatService;
import dev.jhonnik.newyear.tree.Wood;
import dev.jhonnik.newyear.tree.config.TreeConfig;
import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.game.GameObjectService;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.world.SimulatorWorldService;
import lombok.extern.slf4j.Slf4j;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.*;

@Slf4j
public class ElfWorkforceService {

    private final ConfigSupplier<ElfConfig> config;
    private final ConfigSupplier<TreeConfig> treeConfig;
    private final SimulatorWorldService worldService;
    private final ElfStatsService statsService;
    private final GameObjectService gameObjectService;
    private final FlowerService flowerService;
    private final NewYearStatService newYearStatService;

    public ElfWorkforceService(
            ConfigSupplier<ElfConfig> config,
            ConfigSupplier<TreeConfig> treeConfig,
            SimulatorWorldService worldService,
            ElfStatsService statsService,
            GameObjectService gameObjectService,
            FlowerService flowerService,
            NewYearStatService newYearStatService
    ) {
        this.config = config;
        this.treeConfig = treeConfig;
        this.worldService = worldService;
        this.statsService = statsService;
        this.gameObjectService = gameObjectService;
        this.flowerService = flowerService;
        this.newYearStatService = newYearStatService;

        validateConfig(config.get());

        config.onReload(reloaded -> {
            validateConfig(reloaded);
            normalizeOnlinePlayers();
        });
    }

    public void initialize(NewYearPlayer player) {
        normalize(player);
    }

    public void normalize(NewYearPlayer player) {
        ElfConfig elfConfig = config.get();

        ElfWorkforceState workforce = player.getElfWorkforce();

        if (workforce == null) {
            workforce = new ElfWorkforceState();
            player.setElfWorkforce(workforce);
        }

        normalizeRootState(player, workforce, elfConfig);

        for (ElfLocationConfig locationConfig : elfConfig.getLocations()) {
            normalizeLocation(player, workforce, locationConfig, elfConfig.getDonate());
        }
    }

    public ElfSlotState requireSlot(
            NewYearPlayer player,
            String worldId,
            ElfSection section,
            int slotIndex
    ) {
        return findSlot(player, worldId, section, slotIndex)
                .orElseThrow(() ->
                new IllegalArgumentException(
                        "Elf slot not found: "
                                + "worldId=" + worldId
                                + ", section=" + section
                                + ", slotIndex=" + slotIndex
                )
        );
    }

    public List<ElfSlotState> getSlots(NewYearPlayer player, String worldId, ElfSection section) {
        normalize(player);

        return List.copyOf(player.getElfWorkforce().getLocation(worldId).getSlots(section));
    }

    public double getMaximumEnergy(NewYearPlayer player) {
        ElfConfig elfConfig = config.get();
        ElfDonateConfig donate = elfConfig.getDonate();

        double maximum = elfConfig.getEnergy().getMaximum();

        maximum *= newYearStatService.getPositiveMultiplier(player, NewYearStat.ENERGY_CAPACITY);

        if (player.hasPerk(donate.getExtraEnergyPerkId())) {
            maximum *= donate.getEnergyCapacityMultiplier();
        }

        return Math.max(0, maximum);
    }

    public double getEnergyRegenerationPerMinute(NewYearPlayer player) {
        ElfConfig elfConfig = config.get();
        ElfDonateConfig donate = elfConfig.getDonate();

        double regeneration = elfConfig.getEnergy().getRegenerationPerMinute();

        regeneration *= newYearStatService.getPositiveMultiplier(player, NewYearStat.ENERGY_RECOVERY);

        if (player.hasPerk(donate.getFastEnergyRecoveryPerkId())) {
            regeneration *= donate.getEnergyRecoveryMultiplier();
        }

        return Math.max(0, regeneration);
    }

    public boolean canWorkOffline(NewYearPlayer player) {
        String perkId = config.get().getDonate().getOfflineWorkPerkId();

        return player.hasPerk(perkId);
    }

    private void normalizeRootState(NewYearPlayer player, ElfWorkforceState workforce, ElfConfig elfConfig) {
        if (workforce.getLocations() == null) {
            workforce.setLocations(new LinkedHashMap<>()
            );
        }

        double maximumEnergy = getMaximumEnergy(player);

        long now = System.currentTimeMillis();

        if (!workforce.isInitialized()) {
            workforce.setEnergy(clamp(elfConfig.getEnergy().getInitial(), 0, maximumEnergy));

            workforce.setEnergyLocked(false);
            workforce.setLastScheduledElfId(null);
            workforce.setLastSimulationAt(now);
            workforce.setInitialized(true);
            return;
        }

        workforce.setEnergy(clamp(workforce.getEnergy(), 0, maximumEnergy));

        if (workforce.getLastSimulationAt() <= 0 || workforce.getLastSimulationAt() > now) {
            workforce.setLastSimulationAt(now);
        }

        if (workforce.isEnergyLocked() && workforce.getEnergy() >= elfConfig.getEnergy().getRestartThreshold()) {
            workforce.setEnergyLocked(false);
        }
    }

    public Optional<ElfSlotState> findSlot(NewYearPlayer player, String worldId, ElfSection section, int slotIndex) {
        if (worldId == null
                || worldId.isBlank()
                || section == null
                || slotIndex < 0) {
            return Optional.empty();
        }

        normalize(player);

        ElfLocationState location = player.getElfWorkforce().getLocations().get(worldId);

        if (location == null) {
            return Optional.empty();
        }

        return location.getSlots(section).stream()
                .filter(slot -> slot.getIndex() == slotIndex)
                .findFirst();
    }

    private void normalizeLocation(
            NewYearPlayer player,
            ElfWorkforceState workforceState,
            ElfLocationConfig locationConfig,
            ElfDonateConfig donateConfig
    ) {
        String worldId = locationConfig.getWorldId();

        if (!locationConfig.isEnabled()) {
            return;
        }

        ElfLocationState location = workforceState.getLocation(worldId);

        if (location.getSections() == null) {
            location.setSections(new EnumMap<>(ElfSection.class));
        }

        for (Map.Entry<ElfSection, ElfSectionConfig> entry : locationConfig.getSections().entrySet()) {
            ElfSection section = entry.getKey();
            ElfSectionConfig sectionConfig = entry.getValue();

            if (section == null || sectionConfig == null || !sectionConfig.isEnabled()) {
                continue;
            }

            normalizeSection(
                    location,
                    section,
                    sectionConfig,
                    donateConfig
            );
        }
    }

    private void normalizeSection(
            ElfLocationState location,
            ElfSection section,
            ElfSectionConfig sectionConfig,
            ElfDonateConfig donateConfig
    ) {
        List<ElfSlotState> stored = location.getSlots(section);

        Map<Integer, ElfSlotState> byIndex = new HashMap<>();

        for (ElfSlotState slot : stored) {
            if (slot == null || slot.getIndex() < 0) {
                continue;
            }

            ElfSlotState previous = byIndex.putIfAbsent(slot.getIndex(), slot);

            if (previous != null) {
                log.warn(
                        "Duplicate elf slot ignored. "
                                + "section={}, slotIndex={}",
                        section,
                        slot.getIndex()
                );
            }
        }

        int donateSlotCount = Math.max(0, donateConfig.getAdditionalSlotsPerSection());

        int configuredCount = sectionConfig.getTotalSlots(donateSlotCount);

        for (ElfSlotState slot : byIndex.values()) {
            if (slot.getIndex() >= configuredCount && slot.isOccupied()) {
                throw new IllegalStateException(
                        "Configured elf slot count was "
                                + "reduced below occupied slot: "
                                + "section=" + section
                                + ", slotIndex="
                                + slot.getIndex()
                );
            }
        }

        List<ElfSlotState> normalized = new ArrayList<>(configuredCount);

        for (int index = 0; index < configuredCount; index++) {
            ElfSlotState slot = byIndex.get(index);

            if (slot == null) {
                slot = new ElfSlotState(index);
            }

            slot.setIndex(index);

            normalizeElf(slot.getElf(), section, sectionConfig);

            normalized.add(slot);
        }

        location.getSections().put(section, normalized);
    }

    private void normalizeElf(
            ElfState elf,
            ElfSection section,
            ElfSectionConfig sectionConfig
    ) {
        if (elf == null) {
            return;
        }

        if (elf.getId() == null) {
            elf.setId(UUID.randomUUID());
        }

        if (elf.getUpgradeLevels() == null) {
            elf.setUpgradeLevels(
                    new EnumMap<>(ElfUpgradeType.class)
            );
        }

        validateStoredUpgradeLevels(elf, sectionConfig);
        normalizeStoredResources(elf, section);
        normalizeAction(elf, section);
    }

    private void validateStoredUpgradeLevels(ElfState elf, ElfSectionConfig sectionConfig) {
        Iterator<Map.Entry<ElfUpgradeType, Integer>> iterator = elf.getUpgradeLevels().entrySet().iterator();

        while (iterator.hasNext()) {
            Map.Entry<ElfUpgradeType, Integer> entry = iterator.next();

            ElfUpgradeType type = entry.getKey();

            Integer level = entry.getValue();

            if (type == null || level == null || level <= 0) {
                iterator.remove();
                continue;
            }

            if (sectionConfig.requireUpgrade(type).getLevel(level).isEmpty()) {
                throw new IllegalStateException(
                        "Stored elf upgrade level "
                                + "is absent in config: "
                                + "elfId=" + elf.getId()
                                + ", type=" + type
                                + ", level=" + level
                );
            }
        }
    }

    private boolean isValidResource(ElfSection section, String resourceName) {
        if (resourceName == null || resourceName.isBlank()) {
            return false;
        }

        return switch (section) {
            case WOOD -> resourceName.equals(treeConfig.get().getResourceName());
            case FLOWERS -> flowerService.isConfiguredFlower(resourceName);
            case GIFTS -> resourceName.equals("gift-crafting");
        };
    }

    private void normalizeStoredResources(ElfState elf, ElfSection section) {
        Iterator<Map.Entry<String, BigNumber>> iterator = elf.getStoredResources().entrySet().iterator();

        while (iterator.hasNext()) {
            Map.Entry<String, BigNumber> entry = iterator.next();
            String resourceName = entry.getKey();
            BigNumber amount = entry.getValue();

            if (resourceName == null
                    || resourceName.isBlank()
                    || amount == null
                    || !amount.greaterThan(BigNumber.ZERO)) {
                iterator.remove();
                continue;
            }

            if (!isValidResource(section, resourceName)) {
                throw new IllegalStateException(
                        "Elf contains invalid resource: elfId=" + elf.getId()
                                + ", section=" + section
                                + ", resourceName=" + resourceName
                );
            }
        }
    }

    public boolean isLocationAvailable(NewYearPlayer player, ElfLocationConfig location) {
        if (player == null
                || location == null
                || !location.isEnabled()
                || location.getWorldId() == null
                || location.getWorldId().isBlank()) {
            return false;
        }

        return worldService
                .getWorld(location.getWorldId())
                .map(world -> worldService.isAvailable(player, world))
                .orElse(false);
    }

    private void normalizeAction(ElfState elf, ElfSection section) {
        ElfActionState action = elf.getAction();

        if (action == null) {
            return;
        }

        ElfActionType type = action.getType();

        if (type == null) {
            log.warn("Removing elf action without type. elfId={}", elf.getId());
            elf.clearAction();
            return;
        }

        boolean valid = switch (type) {
            case TO_WORK -> isValidToWorkAction(action, section);
            case WORK -> isValidWorkAction(action, section);
            case TO_DELIVERY -> isValidToDeliveryAction(action, elf);
            case DELIVERY -> isValidDeliveryAction(action, elf);
        };

        if (!valid) {
            log.warn("Removing invalid elf action. elfId={}, type={}", elf.getId(), type);
            elf.clearAction();
        }
    }

    private boolean isValidToWorkAction(ElfActionState action, ElfSection section) {
        return action.getStartedAt() == 0
                && action.getFinishesAt() == 0
                && isValidResource(section, action.getResourceName())
                && action.getProducedAmount() == null;
    }

    private boolean isValidWorkAction(ElfActionState action, ElfSection section) {
        return action.getStartedAt() > 0
                && action.getFinishesAt() > action.getStartedAt()
                && isValidResource(section, action.getResourceName())
                && action.getProducedAmount() != null
                && action.getProducedAmount().greaterThan(BigNumber.ZERO);
    }

    private boolean isValidToDeliveryAction(ElfActionState action, ElfState elf) {
        return action.getStartedAt() == 0
                && action.getFinishesAt() == 0
                && !elf.getStoredResources().isEmpty()
                && elf.getStoredAmount().greaterThan(BigNumber.ZERO)
                && action.getResourceName() == null
                && action.getProducedAmount() == null;
    }

    private boolean isValidDeliveryAction(ElfActionState action, ElfState elf) {
        return action.getStartedAt() > 0
                && action.getFinishesAt() > action.getStartedAt()
                && elf.getStoredAmount().greaterThan(BigNumber.ZERO)
                && action.getResourceName() == null
                && action.getProducedAmount() == null;
    }

    public ElfStatus resolveStatus(
            NewYearPlayer player,
            ElfSlotState slot,
            ElfState elf,
            ElfSection section,
            ElfSectionConfig sectionConfig
    ) {
        if (!isSlotAvailable(player, slot, sectionConfig)) {
            return ElfStatus.UNAVAILABLE;
        }

        if (elf.isWorking()) {
            return elf.isInventoryFull() ? ElfStatus.INVENTORY_FULL : ElfStatus.WORKING;
        }

        ElfActionState action = elf.getAction();

        if (action != null) {
            if (action.getType() == ElfActionType.TO_WORK) {
                return ElfStatus.MOVING_TO_WORK;
            }

            if (action.getType() == ElfActionType.TO_DELIVERY) {
                return ElfStatus.MOVING_TO_DELIVERY;
            }
        }

        if (elf.isDelivering()) {
            return ElfStatus.DELIVERING;
        }

        if (elf.isPaused()) {
            return ElfStatus.PAUSED;
        }

        ElfStats stats = statsService.resolve(player, elf, section, sectionConfig);

        boolean canProduce = elf.getStoredAmount().lessThan(new BigNumber(stats.capacity()));

        if (canProduce && player.getElfWorkforce().isEnergyLocked()) {
            return ElfStatus.WAITING_FOR_ENERGY;
        }

        if (elf.isInventoryFull()) return ElfStatus.INVENTORY_FULL;
        if (elf.isWaitingForMaterials()) return ElfStatus.WAITING_FOR_MATERIALS;
        return ElfStatus.IDLE;
    }

    public ElfSlotType getSlotType(ElfSectionConfig sectionConfig, int slotIndex) {
        if (sectionConfig.isRegularSlot(slotIndex)) {
            return ElfSlotType.REGULAR;
        }

        return ElfSlotType.DONATE;
    }

    public boolean isSlotAvailable(NewYearPlayer player, ElfSlotState slot, ElfSectionConfig sectionConfig) {
        if (slot == null || slot.getIndex() < 0) {
            return false;
        }

        if (sectionConfig.isRegularSlot(slot.getIndex())) {
            return slot.isPurchased();
        }

        int donateCount = Math.max(0, config.get().getDonate().getAdditionalSlotsPerSection());

        if (!sectionConfig.isDonateSlot(slot.getIndex(), donateCount)) {
            return false;
        }

        return player.hasPerk(config.get().getDonate().getExtraSlotPerkId());
    }

    private void normalizeOnlinePlayers() {
        for (Player bukkitPlayer : Bukkit.getOnlinePlayers()) {
            NewYearPlayer player = bukkitPlayer.getBungeePlayer();

            if (player != null) {
                normalize(player);
            }
        }
    }

    private void validateConfig(ElfConfig elfConfig) {
        Map<String, ElfLocationConfig> locationsById = new HashMap<>();

        double restartThreshold = elfConfig.getEnergy().getRestartThreshold();

        for (ElfLocationConfig location : elfConfig.getLocations()) {
            String worldId = location.getWorldId();

            if (locationsById.putIfAbsent(worldId, location) != null) {
                throw new IllegalStateException("Duplicate elf location config: " + worldId);
            }

            if (worldService.getWorld(worldId).isEmpty()) {
                throw new IllegalStateException("Elf location references unknown world: worldId=" + worldId);
            }

            for (Map.Entry<ElfSection, ElfSectionConfig> entry : location.getSections().entrySet()) {
                validateSection(
                        worldId,
                        entry.getKey(),
                        entry.getValue(),
                        elfConfig.getDonate(),
                        restartThreshold
                );
            }
        }

        ElfEnergyConfig energy = elfConfig.getEnergy();

        double initial = energy.getInitial();

        double maximum = energy.getMaximum();

        double regeneration = energy.getRegenerationPerMinute();

        double threshold = energy.getRestartThreshold();

        if (!Double.isFinite(initial) || initial < 0) {
            throw new IllegalStateException("Invalid initial elf energy");
        }

        if (!Double.isFinite(maximum) || maximum <= 0) {
            throw new IllegalStateException("Invalid maximum elf energy");
        }

        if (!Double.isFinite(regeneration) || regeneration < 0) {
            throw new IllegalStateException("Invalid elf energy regeneration");
        }

        if (!Double.isFinite(threshold) || threshold <= 0 || threshold > maximum) {
            throw new IllegalStateException("Invalid elf energy restart threshold");
        }

        if (initial > maximum) {
            throw new IllegalStateException(
                    "Initial elf energy exceeds maximum"
            );
        }
    }

    private void validateSection(
            String worldId,
            ElfSection section,
            ElfSectionConfig sectionConfig,
            ElfDonateConfig donateConfig,
            double restartThreshold
    ) {
        if (section == null || sectionConfig == null) {
            throw new IllegalStateException("Null elf section config: worldId=" + worldId);
        }

        int regularSlots = sectionConfig.getRegularSlots();
        int donateSlots = Math.max(0, donateConfig.getAdditionalSlotsPerSection());
        int totalSlots = regularSlots + donateSlots;

        if (sectionConfig.getSlots().size() != totalSlots) {
            throw new IllegalStateException(
                    "Elf visual slot count must equal total slot count: worldId="
                            + worldId
                            + ", section=" + section
                            + ", expected=" + totalSlots
                            + ", actual=" + sectionConfig.getSlots().size()
            );
        }

        for (int index = 0; index < totalSlots; index++) {
            ElfSlotConfig visual = sectionConfig.requireSlot(index);

            if (visual.getModelDisplay() == null || !visual.getModelDisplay().isValid()) {
                throw new IllegalStateException(
                        "Elf model is not configured: worldId="
                                + worldId
                                + ", section=" + section
                                + ", slotIndex=" + index
                );
            }
        }

        if (sectionConfig.getSlotPurchaseCosts().size() != regularSlots) {
            throw new IllegalStateException(
                    "Elf slot cost count must equal regularSlots: worldId="
                            + worldId
                            + ", section=" + section
            );
        }

        if (sectionConfig.getElfPurchaseCosts().size() != totalSlots) {
            throw new IllegalStateException(
                    "Elf purchase cost count must equal total slot count: worldId="
                            + worldId
                            + ", section="
                            + section
                            + ", expected="
                            + totalSlots
                            + ", actual="
                            + sectionConfig.getElfPurchaseCosts().size()
            );
        }

        validateCosts(
                sectionConfig.getSlotPurchaseCosts(),
                "slot",
                worldId,
                section
        );

        validateCosts(
                sectionConfig.getElfPurchaseCosts(),
                "elf",
                worldId,
                section
        );

        validateResources(
                worldId,
                section,
                sectionConfig
        );

        if (sectionConfig.getResourceLevel() <= 0) {
            throw new IllegalStateException("Elf resourceLevel must be positive");
        }

        if (section == ElfSection.GIFTS) {
            requireGiftBatchSize(sectionConfig.getInitialEfficiency());
        }

        double energyPerCycle = sectionConfig.getEnergyPerCycle();

        if (!Double.isFinite(energyPerCycle) || energyPerCycle <= 0 || energyPerCycle > restartThreshold) {
            throw new IllegalStateException("Invalid elf energyPerCycle: " + energyPerCycle);
        }

        List<ElfUpgradeType> required = section == ElfSection.GIFTS
                ? List.of(ElfUpgradeType.EFFICIENCY, ElfUpgradeType.SPEED, ElfUpgradeType.ENERGY_EFFICIENCY)
                : List.of(ElfUpgradeType.EFFICIENCY, ElfUpgradeType.SPEED, ElfUpgradeType.CAPACITY, ElfUpgradeType.DELIVERY_SPEED);
        for (ElfUpgradeType type : required) {
            sectionConfig.requireUpgrade(type);
        }
        for (ElfUpgradeType type : sectionConfig.getUpgrades().keySet()) {
            validateUpgrade(
                    type,
                    sectionConfig,
                    sectionConfig.requireUpgrade(type),
                    worldId,
                    section
            );
        }
    }

    private void validateCosts(
            List<BigNumber> costs,
            String name,
            String worldId,
            ElfSection section
    ) {
        for (int index = 0;
             index < costs.size();
             index++) {
            BigNumber cost = costs.get(index);

            if (cost == null || cost.lessThan(BigNumber.ZERO)) {
                throw new IllegalStateException(
                        "Invalid " + name
                                + " cost: worldId="
                                + worldId
                                + ", section=" + section
                                + ", index=" + index
                );
            }
        }
    }

    private void validateResources(
            String worldId,
            ElfSection section,
            ElfSectionConfig sectionConfig
    ) {
        if (section == ElfSection.GIFTS) {
            return;
        }
        List<String> resourceNames = switch (section) {
            case WOOD -> List.of(treeConfig.get().getResourceName());
            case FLOWERS -> flowerService.getConfiguredFlowerNames();
            case GIFTS -> List.of();
        };

        if (resourceNames.isEmpty()) {
            throw new IllegalStateException("No elf resources configured: worldId=" + worldId + ", section=" + section);
        }

        for (String resourceName : resourceNames) {
            if (resourceName == null || resourceName.isBlank()) {
                throw new IllegalStateException("Blank elf resource: worldId=" + worldId + ", section=" + section);
            }

            GameObject created = gameObjectService.create(resourceName);

            if (!(created instanceof LevelledGameObject)) {
                throw new IllegalStateException(
                        "Elf resource must be levelled: worldId=" + worldId
                                + ", section=" + section
                                + ", resource=" + resourceName
                );
            }

            boolean correctType = switch (section) {
                case WOOD -> created instanceof Wood;
                case FLOWERS -> created instanceof Flower;
                case GIFTS -> false;
            };

            if (!correctType) {
                throw new IllegalStateException(
                        "Elf resource has invalid type: worldId=" + worldId
                                + ", section=" + section
                                + ", resource=" + resourceName
                                + ", actualType=" + created.getClass().getName()
                );
            }
        }
    }

    private void validateUpgrade(
            ElfUpgradeType type,
            ElfSectionConfig sectionConfig,
            ElfUpgradeConfig upgrade,
            String worldId,
            ElfSection section
    ) {
        List<ElfUpgradeLevelConfig> levels = new ArrayList<>(upgrade.getLevels());

        levels.sort(Comparator.comparingInt(ElfUpgradeLevelConfig::getLevel));

        double previousValue =
                switch (type) {
                    case ENERGY_EFFICIENCY -> sectionConfig.getEnergyPerCycle();
                    case EFFICIENCY ->
                            sectionConfig.getInitialEfficiency();

                    case CAPACITY ->
                            sectionConfig.getInitialCapacity();

                    case SPEED ->
                            sectionConfig.getInitialCycleDuration().toMillis() / 1_000.0;

                    case DELIVERY_SPEED ->
                            sectionConfig.getInitialDeliveryDuration().toMillis() / 1_000.0;
                };

        for (int index = 0; index < levels.size(); index++) {
            ElfUpgradeLevelConfig level = levels.get(index);

            int expectedLevel = index + 1;

            if (level.getLevel() != expectedLevel) {
                throw new IllegalStateException(
                        "Elf upgrade levels must be "
                                + "sequential: type="
                                + type
                                + ", expected="
                                + expectedLevel
                                + ", worldId="
                                + worldId
                                + ", section="
                                + section
                );
            }

            if (level.getCost() == null || level.getCost().lessThan(BigNumber.ZERO)) {
                throw new IllegalStateException(
                        "Invalid elf upgrade cost: "
                                + "type=" + type
                                + ", level="
                                + level.getLevel()
                );
            }

            double value = level.getValue();

            if (section == ElfSection.GIFTS && type == ElfUpgradeType.EFFICIENCY) {
                requireGiftBatchSize(value);
            }

            if (!Double.isFinite(value) || value <= 0) {
                throw new IllegalStateException(
                        "Invalid elf upgrade value: "
                                + "type=" + type
                                + ", level="
                                + level.getLevel()
                );
            }

            boolean correctDirection =
                    switch (type) {
                        case EFFICIENCY,
                             CAPACITY ->
                                value > previousValue;

                        case SPEED,
                             DELIVERY_SPEED,
                             ENERGY_EFFICIENCY ->
                                value < previousValue;
                    };

            if (!correctDirection) {
                throw new IllegalStateException(
                        "Invalid elf upgrade progression: "
                                + "type=" + type
                                + ", level="
                                + level.getLevel()
                                + ", previousValue="
                                + previousValue
                                + ", value=" + value
                                + ", worldId="
                                + worldId
                                + ", section="
                                + section
                );
            }

            previousValue = value;
        }
    }

    private void requireGiftBatchSize(double value) {
        if (!Double.isFinite(value) || value < 1 || value > 64 || value != Math.floor(value)) {
            throw new IllegalStateException("Elf gift batch size must be a whole number from 1 to 64");
        }
    }

    private double clamp(double value, double minimum, double maximum) {
        if (!Double.isFinite(value)) {
            return minimum;
        }

        return Math.max(minimum, Math.min(value, maximum));
    }
}
