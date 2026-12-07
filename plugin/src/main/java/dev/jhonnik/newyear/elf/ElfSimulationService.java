package dev.jhonnik.newyear.elf;

import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.jhonnik.newyear.i18n.NewYearI18n;
import dev.jhonnik.newyear.elf.config.ElfConfig;
import dev.jhonnik.newyear.gift.craft.GiftCraftService;
import dev.jhonnik.newyear.gift.config.persistent.GiftDocument;
import dev.jhonnik.newyear.elf.config.ElfLocationConfig;
import dev.jhonnik.newyear.elf.config.ElfSectionConfig;
import dev.jhonnik.newyear.flower.FlowerService;
import dev.jhonnik.newyear.level.LevelledGameObject;
import dev.jhonnik.newyear.player.NewYearPlayer;
import dev.jhonnik.newyear.recycler.RecyclerService;
import dev.jhonnik.newyear.recycler.RecyclerSimulationContext;
import dev.jhonnik.newyear.resource.NewYearResourceObject;
import dev.jhonnik.newyear.tree.config.TreeConfig;
import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.game.GameObjectService;
import dev.matswuuu.simulator.number.BigNumber;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.*;

public final class ElfSimulationService {

    private final ConfigSupplier<ElfConfig> config;
    private final ElfWorkforceService workforceService;
    private final ElfStatsService statsService;
    private final GameObjectService objects;
    private final RecyclerService recyclerService;
    private final FlowerService flowerService;
    private final ConfigSupplier<TreeConfig> treeConfig;
    private final ElfVisualService visualService;
    private final GiftCraftService giftCraftService;

    public ElfSimulationService(
            ConfigSupplier<ElfConfig> config,
            ConfigSupplier<TreeConfig> treeConfig,
            ElfWorkforceService workforceService,
            ElfStatsService statsService,
            GameObjectService objects,
            RecyclerService recyclerService,
            FlowerService flowerService,
            ElfVisualService visualService,
            GiftCraftService giftCraftService
    ) {
        this.config = config;
        this.treeConfig = treeConfig;
        this.workforceService = workforceService;
        this.statsService = statsService;
        this.objects = objects;
        this.recyclerService = recyclerService;
        this.flowerService = flowerService;
        this.visualService = visualService;
        this.giftCraftService = giftCraftService;
    }


    public void initializeOffline(NewYearPlayer player, long now, RecyclerSimulationContext recyclerContext) {
        player.setPendingElfOfflineReport(null);
        workforceService.normalize(player);

        ElfWorkforceState workforce = player.getElfWorkforce();
        long previous = workforce.getLastSimulationAt();

        if (previous <= 0 || previous >= now) {
            workforce.setLastSimulationAt(now);
            return;
        }

        long offlineMillis = now - previous;

        if (!workforceService.canWorkOffline(player)) {
            regenerateEnergy(player, offlineMillis);
            shiftActions(player, offlineMillis);
            unlockEnergyIfReady(player);
            workforce.setLastSimulationAt(now);
            return;
        }

        List<ElfWorker> workers = collectWorkers(player);
        Map<String, BigNumber> production = new LinkedHashMap<>();

        for (ElfWorker worker : workers) {
            ElfActionState action = worker.elf().getAction();
            if (action == null || !action.isTimed()) {
                continue;
            }

            long remaining = Math.max(0, action.getFinishesAt() - previous);
            action.setFinishesAt(
                    saturatedAdd(previous, saturatedAdd(remaining, remaining))
            );
        }

        process(player, now, true, production, recyclerContext);

        for (ElfWorker worker : workers) {
            ElfActionState action = worker.elf().getAction();
            if (action == null || !action.isTimed()) {
                continue;
            }

            long remaining = Math.max(0, action.getFinishesAt() - now);
            long onlineRemaining = remaining / 2 + remaining % 2;

            action.setStartedAt(now);
            action.setFinishesAt(saturatedAdd(now, onlineRemaining));
        }

        String report = NewYearI18n.ELF_ELF_SIMULATION_SERVICE_OFFLINE_REPORT_HEADER;
        if (production.isEmpty()) {
            report = SimulatorI18n.of(NewYearI18n.COMMON_JOIN_TEXT, report,
                    NewYearI18n.ELF_ELF_SIMULATION_SERVICE_OFFLINE_REPORT_EMPTY);
        } else {
            for (var entry : production.entrySet()) {
                String line = SimulatorI18n.of(NewYearI18n.ELF_ELF_SIMULATION_SERVICE_OFFLINE_REPORT_LINE,
                        entry.getKey(), entry.getValue().getFormatted());
                report = SimulatorI18n.of(NewYearI18n.COMMON_JOIN_TEXT, report, line);
            }
        }

        player.setPendingElfOfflineReport(report);
    }

    public void tick() {
        long now = System.currentTimeMillis();
        for (Player bukkitPlayer : Bukkit.getOnlinePlayers()) {
            NewYearPlayer player = bukkitPlayer.getBungeePlayer();
            if (player != null) {
                process(player, now);
            }
        }
    }

    public void process(NewYearPlayer player, long targetTime) {
        process(player, targetTime, false, null, null);
    }

    private void process(
            NewYearPlayer player,
            long targetTime,
            boolean virtualOffline,
            Map<String, BigNumber> production,
            RecyclerSimulationContext recyclerContext
    ) {
        workforceService.normalize(player);

        ElfWorkforceState workforce = player.getElfWorkforce();
        long simulationTime = workforce.getLastSimulationAt();

        if (simulationTime <= 0 || simulationTime > targetTime) {
            workforce.setLastSimulationAt(targetTime);
            return;
        }

        List<ElfWorker> workers = collectWorkers(player);

        if (!virtualOffline) {
            pauseHiddenActions(
                    player,
                    workers,
                    targetTime - simulationTime
            );
        }

        int maximumCompletions = virtualOffline ? Integer.MAX_VALUE : config.get().getMaximumCompletionsPerTick();

        int completions = 0;

        while (true) {
            unlockEnergyIfReady(player);
            if (!virtualOffline) {
                cancelLostVisibleWork(player, workers);
            }

            startDeliveries(player, workers, virtualOffline);

            startWork(player, workers, simulationTime, virtualOffline);

            advanceTravels(player, workers, simulationTime, targetTime, virtualOffline);

            int completed = completeDueActions(
                    player,
                    workers,
                    simulationTime,
                    maximumCompletions - completions,
                    virtualOffline,
                    production,
                    recyclerContext
            );

            if (!virtualOffline) {
                completions += completed;

                if (completions >= maximumCompletions) {
                    workforce.setLastSimulationAt(simulationTime);
                    return;
                }
            }

            if (completed > 0) {
                continue;
            }

            if (simulationTime >= targetTime) {
                workforce.setLastSimulationAt(targetTime);
                return;
            }

            long nextEvent = findNextEventTime(player, workers, simulationTime, targetTime);

            if (nextEvent <= simulationTime) {
                nextEvent = targetTime;
            }

            regenerateEnergy(player, nextEvent - simulationTime);

            simulationTime = nextEvent;
        }
    }

    private void cancelLostVisibleWork(NewYearPlayer player, List<ElfWorker> workers) {
        for (ElfWorker worker : workers) {
            ElfActionState action = worker.elf().getAction();

            if (action == null || action.getType() != ElfActionType.WORK) {
                continue;
            }

            if (!visualService.isVisibleWorld(player, worker.worldId())) {
                continue;
            }

            if (worker.section() != ElfSection.GIFTS && visualService.hasLostWorkTarget(player, worker)) {
                worker.elf().clearAction();
            }
        }
    }

    private void pauseHiddenActions(
            NewYearPlayer player,
            List<ElfWorker> workers,
            long elapsedMillis
    ) {
        if (elapsedMillis <= 0) {
            return;
        }

        for (ElfWorker worker : workers) {
            if (visualService.isVisibleWorld(player, worker.worldId())) {
                continue;
            }

            ElfActionState action = worker.elf().getAction();

            if (action == null || !action.isTimed()) {
                continue;
            }

            action.setStartedAt(saturatedAdd(action.getStartedAt(), elapsedMillis));

            action.setFinishesAt(saturatedAdd(action.getFinishesAt(), elapsedMillis));
        }
    }

    private void advanceTravels(
            NewYearPlayer player,
            List<ElfWorker> workers,
            long simulationTime,
            long targetTime,
            boolean virtualOffline
    ) {
        ElfWorkforceState workforce = player.getElfWorkforce();

        for (ElfWorker worker : workers) {
            ElfState elf = worker.elf();
            ElfActionState action = elf.getAction();

            if (action == null || !action.isMoving()) {
                continue;
            }

            boolean visible = !virtualOffline && visualService.isVisibleWorld(player, worker.worldId());

            if (!visible && !virtualOffline) {
                continue;
            }

            long startedAt = visible ? targetTime : simulationTime;
            long durationMultiplier = virtualOffline ? 2L : 1L;

            if (action.getType() == ElfActionType.TO_DELIVERY) {
                if (visible && !visualService.canStartDelivery(player, worker)) {
                    continue;
                }

                ElfStats stats = statsService.resolve(player, elf, worker.section(), worker.sectionConfig());

                elf.setAction(
                        ElfActionState.delivery(
                                startedAt,
                                saturatedAdd(
                                        startedAt,
                                        Math.multiplyExact(stats.deliveryDurationMillis(), durationMultiplier)
                                )
                        )
                );
                continue;
            }

            if (elf.isPaused()) {
                elf.clearAction();
                continue;
            }

            if (workforce.isEnergyLocked()) {
                continue;
            }

            if (visible && visualService.hasNoWorkTarget(player, worker)) {
                elf.clearAction();
                continue;
            }

            if (visible && !visualService.canStartWork(player, worker)) {
                continue;
            }

            ElfStats stats = statsService.resolve(player, elf, worker.section(), worker.sectionConfig());

            BigNumber remaining = new BigNumber(stats.capacity()).subtract(elf.getStoredAmount());

            if (!remaining.greaterThan(BigNumber.ZERO)) {
                elf.clearAction();
                continue;
            }

            if (!consumeEnergy(player, stats.energyPerCycle())) {
                workforce.setEnergyLocked(true);
                continue;
            }

            BigNumber produced = new BigNumber(stats.efficiency());

            if (produced.greaterThan(remaining)) {
                produced = remaining;
            }

            elf.setAction(
                    ElfActionState.work(
                            startedAt,
                            saturatedAdd(
                                    startedAt,
                                    Math.multiplyExact(stats.cycleDurationMillis(), durationMultiplier)
                            ),
                            action.getResourceName(),
                            produced
                    )
            );
        }
    }

    private List<ElfWorker> collectWorkers(NewYearPlayer player) {
        List<ElfWorker> result = new ArrayList<>();
        ElfConfig elfConfig = config.get();

        for (ElfLocationConfig locationConfig : elfConfig.getLocations()) {
            if (!workforceService.isLocationAvailable(player, locationConfig)) {
                continue;
            }

            ElfLocationState location = player.getElfWorkforce().getLocation(locationConfig.getWorldId());

            for (Map.Entry<ElfSection, ElfSectionConfig> entry : locationConfig.getSections().entrySet()) {
                ElfSection section = entry.getKey();
                ElfSectionConfig sectionConfig = entry.getValue();

                if (section == null || sectionConfig == null || !sectionConfig.isEnabled()) {
                    continue;
                }

                List<ElfSlotState> slots = new ArrayList<>(location.getSlots(section));
                slots.sort(Comparator.comparingInt(ElfSlotState::getIndex));

                for (ElfSlotState slot : slots) {
                    if (!slot.isOccupied() || !workforceService.isSlotAvailable(player, slot, sectionConfig)) {
                        continue;
                    }

                    result.add(new ElfWorker(locationConfig.getWorldId(), section, slot, slot.getElf(), sectionConfig));
                }
            }
        }

        return result;
    }

    private int completeDueActions(
            NewYearPlayer player,
            List<ElfWorker> workers,
            long now,
            int maximum,
            boolean virtualOffline,
            Map<String, BigNumber> production,
            RecyclerSimulationContext recyclerContext
    ) {
        int completed = 0;

        for (ElfWorker worker : workers) {
            if (completed >= maximum) {
                break;
            }

            boolean visible = !virtualOffline && visualService.isVisibleWorld(player, worker.worldId());

            if (!visible && !virtualOffline) {
                continue;
            }

            ElfActionState action = worker.elf().getAction();

            if (action == null || !action.isTimed() || action.getFinishesAt() > now) {
                continue;
            }

            if (worker.section() == ElfSection.GIFTS) {
                if (completeGiftWork(player, worker, production)) {
                    completed++;
                }
                continue;
            }

            if (action.getType() == ElfActionType.WORK) {
                if (visible && !visualService.canCompleteWork(player, worker)) {
                    continue;
                }

                if (production != null) {
                    GameObject resource = objects.create(action.getResourceName());

                    String label = SimulatorI18n.of(NewYearI18n.ELF_ELF_SIMULATION_SERVICE_OFFLINE_REPORT_ITEM,
                            resource.getDisplayName(), worker.sectionConfig().getResourceLevel());

                    production.merge(label, action.getProducedAmount(), BigNumber::add);
                }

                completeWork(worker);
            } else if (action.getType() == ElfActionType.DELIVERY) {
                if (visible && !visualService.canCompleteDelivery(player, worker)) {
                    continue;
                }

                completeDelivery(player, worker, now, recyclerContext);
            }

            completed++;
        }

        return completed;
    }

    private void completeWork(ElfWorker worker) {
        ElfState elf = worker.elf();
        ElfActionState action = elf.getAction();

        elf.addStoredResource(action.getResourceName(), action.getProducedAmount());
        elf.clearAction();
    }

    private void completeDelivery(
            NewYearPlayer player,
            ElfWorker worker,
            long completedAt,
            RecyclerSimulationContext recyclerContext
    ) {
        ElfState elf = worker.elf();

        List<NewYearResourceObject> resources = createResources(elf, worker.sectionConfig());

        if (resources.isEmpty()) {
            throw new IllegalStateException(
                    "Elf delivery has no resources: "
                            + "elfId=" + elf.getId()
                            + ", worldId="
                            + worker.worldId()
                            + ", section="
                            + worker.section()
                            + ", slotIndex="
                            + worker.slot().getIndex()
            );
        }

        boolean accepted = recyclerService.acceptAll(
                player,
                resources,
                completedAt,
                recyclerContext
        );

        if (!accepted) {
            throw new IllegalStateException(
                    "Recycler rejected validated "
                            + "elf resources: elfId="
                            + elf.getId()
                            + ", worldId="
                            + worker.worldId()
                            + ", section="
                            + worker.section()
                            + ", slotIndex="
                            + worker.slot().getIndex()
            );
        }

        elf.clearAction();
        elf.clearStoredResources();
    }

    private List<NewYearResourceObject> createResources(ElfState elf, ElfSectionConfig sectionConfig) {
        List<NewYearResourceObject> result = new ArrayList<>();

        for (Map.Entry<String, BigNumber> entry : elf.getStoredResources().entrySet()) {
            if (entry.getValue() == null || !entry.getValue().greaterThan(BigNumber.ZERO)) {
                continue;
            }

            GameObject created = objects.create(entry.getKey());

            if (!(created instanceof NewYearResourceObject resource) || !(created instanceof LevelledGameObject levelled)) {
                throw new IllegalStateException("Elf resource is invalid: " + entry.getKey());
            }

            levelled.setLevel(sectionConfig.getResourceLevel());
            resource.setQuantity(entry.getValue());
            result.add(resource);
        }

        return result;
    }

    private void startDeliveries(
            NewYearPlayer player,
            List<ElfWorker> workers,
            boolean virtualOffline
    ) {
        for (ElfWorker worker : workers) {
            if (worker.section() == ElfSection.GIFTS) {
                continue;
            }
            if (!virtualOffline && !visualService.isVisibleWorld(player, worker.worldId())) {
                continue;
            }

            ElfState elf = worker.elf();

            if (elf.hasActiveAction() || !elf.getStoredAmount().greaterThan(BigNumber.ZERO)) {
                continue;
            }

            ElfStats stats = statsService.resolve(player, elf, worker.section(), worker.sectionConfig());

            BigNumber capacity = new BigNumber(stats.capacity());

            boolean full = !elf.getStoredAmount().lessThan(capacity);

            if (!full && !elf.isPaused()) {
                continue;
            }

            elf.setAction(ElfActionState.toDelivery());
        }
    }

    private void startWork(NewYearPlayer player, List<ElfWorker> workers, long now, boolean virtualOffline) {
        ElfWorkforceState workforce = player.getElfWorkforce();

        if (workers.isEmpty() || workforce.isEnergyLocked()) {
            return;
        }

        int startIndex = findStartIndex(workers, workforce.getLastScheduledElfId());

        for (int offset = 0; offset < workers.size(); offset++) {
            int index = (startIndex + offset) % workers.size();
            ElfWorker worker = workers.get(index);

            if (!virtualOffline && !visualService.isVisibleWorld(player, worker.worldId())) {
                continue;
            }

            ElfState elf = worker.elf();

            if (elf.isPaused() || elf.hasActiveAction()) {
                continue;
            }

            ElfStats stats = statsService.resolve(player, elf, worker.section(), worker.sectionConfig());

            if (worker.section() == ElfSection.GIFTS) {
                startGiftWork(player, worker, stats, now, virtualOffline);
                workforce.setLastScheduledElfId(elf.getId());
                continue;
            }

            BigNumber capacity = new BigNumber(stats.capacity());

            if (!elf.getStoredAmount().lessThan(capacity)) {
                continue;
            }

            boolean visible = !virtualOffline && visualService.isVisibleWorld(player, worker.worldId());

            ElfWorkTarget target = null;
            String resourceName;

            if (visible) {
                target = visualService.chooseTarget(player, worker).orElse(null);

                if (target == null) {
                    continue;
                }

                resourceName = target.resourceName();
            } else {
                resourceName = switch (worker.section()) {
                    case WOOD -> treeConfig.get().getResourceName();
                    case FLOWERS -> flowerService.pickRandomDefinition(player).getName();
                    case GIFTS -> throw new IllegalStateException("Gift workers do not gather resources");
                };
            }

            ElfActionState travel = ElfActionState.toWork(resourceName);

            elf.setAction(travel);

            if (visible && !visualService.assignTarget(player, worker, target)) {
                elf.clearAction();
                continue;
            }

            workforce.setLastScheduledElfId(elf.getId());
        }
    }

    private void startGiftWork(NewYearPlayer player, ElfWorker worker, ElfStats stats, long now, boolean offline) {
        ElfState elf = worker.elf();
        elf.setWaitingForMaterials(false);
        elf.setInventoryFull(false);
        if (!elf.getPendingGifts().isEmpty()) {
            elf.setAction(ElfActionState.work(now, saturatedAdd(now, 1), "gift-crafting",
                    new BigNumber(elf.getPendingGifts().size())));
            return;
        }
        if (giftCraftService.getAvailableGiftSlots(player) == 0) {
            elf.setInventoryFull(true);
            return;
        }
        int affordable = isTireless(player) ? 64 : (int) Math.min(64, Math.floor(
                (player.getElfWorkforce().getEnergy() + 1.0E-9) / stats.energyPerCycle()));
        if (affordable == 0) {
            player.getElfWorkforce().setEnergyLocked(true);
            return;
        }
        int maximum = Math.min(affordable, (int) stats.efficiency());
        List<GiftDocument> gifts = giftCraftService.reserveAutomaticGifts(
                player, worker.sectionConfig().getResourceLevel(), maximum, elf.getGiftSettings());
        if (gifts.isEmpty()) {
            elf.setWaitingForMaterials(true);
            return;
        }
        elf.getPendingGifts().addAll(gifts);
        consumeEnergy(player, stats.energyPerCycle() * gifts.size());
        long duration = Math.multiplyExact(stats.cycleDurationMillis(), offline ? 2L : 1L);
        elf.setAction(ElfActionState.work(now, saturatedAdd(now, duration), "gift-crafting",
                new BigNumber(gifts.size())));
    }

    private boolean completeGiftWork(NewYearPlayer player, ElfWorker worker, Map<String, BigNumber> production) {
        ElfState elf = worker.elf();
        Iterator<GiftDocument> iterator = elf.getPendingGifts().iterator();
        while (iterator.hasNext()) {
            if (!giftCraftService.deliverAutomaticGift(player, iterator.next())) {
                elf.setInventoryFull(true);
                return false;
            }
            iterator.remove();
            if (production != null) {
                String label = SimulatorI18n.of(NewYearI18n.ELF_ELF_SIMULATION_SERVICE_OFFLINE_REPORT_ITEM,
                        NewYearI18n.ELF_ELF_SIMULATION_SERVICE_OFFLINE_REPORT_GIFTS, worker.sectionConfig().getResourceLevel());
                production.merge(label, new BigNumber(1), BigNumber::add);
            }
        }
        elf.setInventoryFull(false);
        elf.clearAction();
        return true;
    }

    private int findStartIndex(List<ElfWorker> workers, UUID lastScheduled) {
        if (lastScheduled == null) {
            return 0;
        }

        for (int index = 0; index < workers.size(); index++) {
            if (lastScheduled.equals(workers.get(index).elf().getId())) {
                return (index + 1) % workers.size();
            }
        }

        return 0;
    }

    private long findNextEventTime(NewYearPlayer player, List<ElfWorker> workers, long simulationTime, long targetTime) {
        long result = targetTime;

        for (ElfWorker worker : workers) {
            ElfActionState action = worker.elf().getAction();
            if (action != null && action.isTimed() && action.getFinishesAt() > simulationTime) {
                result = Math.min(result, action.getFinishesAt());
            }
        }

        if (player.getElfWorkforce().isEnergyLocked()) {
            long untilUnlock = millisUntilEnergyRestart(player);
            if (untilUnlock != Long.MAX_VALUE) {
                result = Math.min(result, saturatedAdd(simulationTime, untilUnlock));
            }
        }

        return result;
    }

    private void regenerateEnergy(NewYearPlayer player, long elapsedMillis) {
        if (elapsedMillis <= 0) {
            return;
        }

        double regeneration = workforceService.getEnergyRegenerationPerMinute(player);
        if (regeneration <= 0) {
            return;
        }

        ElfWorkforceState workforce = player.getElfWorkforce();
        double generated = regeneration * elapsedMillis / 60_000.0;

        workforce.setEnergy(Math.min(workforceService.getMaximumEnergy(player), workforce.getEnergy() + generated));
    }

    private boolean isTireless(NewYearPlayer player) {
        return player.hasPerk(config.get().getDonate().getTirelessPerkId());
    }

    private boolean consumeEnergy(NewYearPlayer player, double amount) {
        if (isTireless(player)) {
            return true;
        }
        ElfWorkforceState workforce = player.getElfWorkforce();

        if (workforce.getEnergy() + 1.0E-9 < amount) {
            return false;
        }

        workforce.setEnergy(Math.max(0, workforce.getEnergy() - amount));
        return true;
    }

    private void unlockEnergyIfReady(NewYearPlayer player) {
        ElfWorkforceState workforce = player.getElfWorkforce();

        if (workforce.isEnergyLocked() && (isTireless(player)
                || workforce.getEnergy() >= config.get().getEnergy().getRestartThreshold())) {
            workforce.setEnergyLocked(false);
        }
    }

    private long millisUntilEnergyRestart(NewYearPlayer player) {
        if (isTireless(player)) {
            return 0;
        }
        ElfWorkforceState workforce = player.getElfWorkforce();
        double threshold = config.get().getEnergy().getRestartThreshold();

        if (workforce.getEnergy() >= threshold) {
            return 0;
        }

        double regeneration = workforceService.getEnergyRegenerationPerMinute(player);
        if (regeneration <= 0) {
            return Long.MAX_VALUE;
        }

        double millis = (threshold - workforce.getEnergy()) / regeneration * 60_000.0;

        if (!Double.isFinite(millis) || millis >= Long.MAX_VALUE) {
            return Long.MAX_VALUE;
        }

        return Math.max(1, (long) Math.ceil(millis));
    }

    private void shiftActions(NewYearPlayer player, long elapsedMillis) {
        for (ElfWorker worker : collectWorkers(player)) {
            ElfActionState action = worker.elf().getAction();

            if (action == null || !action.isTimed()) {
                continue;
            }

            action.setStartedAt(saturatedAdd(action.getStartedAt(), elapsedMillis));
            action.setFinishesAt(saturatedAdd(action.getFinishesAt(), elapsedMillis));
        }
    }

    private long saturatedAdd(long first, long second) {
        try {
            return Math.addExact(first, second);
        } catch (ArithmeticException exception) {
            return Long.MAX_VALUE;
        }
    }

    public void initializeFresh(NewYearPlayer player) {
        workforceService.normalize(player);
        player.getElfWorkforce().setLastSimulationAt(System.currentTimeMillis());
        player.setPendingElfOfflineReport(null);
    }
}
