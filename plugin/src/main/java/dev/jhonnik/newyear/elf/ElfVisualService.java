package dev.jhonnik.newyear.elf;

import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.jhonnik.newyear.i18n.NewYearI18n;
import dev.jhonnik.newyear.elf.config.ElfConfig;
import dev.jhonnik.newyear.elf.config.ElfLocationConfig;
import dev.jhonnik.newyear.elf.config.ElfSectionConfig;
import dev.jhonnik.newyear.player.NewYearPlayer;
import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.fakeentity.FakeEntityAPI;
import dev.matswuuu.fakeentity.entity.FakeEntityType;
import dev.matswuuu.fakeentity.entity.SimpleFakeLivingEntity;
import dev.matswuuu.simulator.util.WorldUtils;
import dev.matswuuu.simulator.world.CustomBlockData;
import dev.matswuuu.simulator.world.CustomWorldData;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;

import java.util.*;

public final class ElfVisualService {

    private static final double MOVEMENT_SPEED = 3.0;
    private static final double ARRIVAL_DISTANCE = 0.10;
    private static final double WORK_APPROACH_OFFSET = 0.30;
    private static final double STATUS_Y_OFFSET = -0.45D;

    private final ConfigSupplier<ElfConfig> config;
    private final ElfTargetService targets;
    private final ElfWorkforceService workforce;
    /**
     * Owner id to the elves shown to that player, by elf id.
     */
    private final Map<UUID, Map<UUID, VisualState>> states = new HashMap<>();
    private final Set<UUID> enabledPlayers = new HashSet<>();

    public ElfVisualService(
            ConfigSupplier<ElfConfig> config,
            ElfTargetService targets,
            ElfWorkforceService workforce
    ) {
        this.config = config;
        this.targets = targets;
        this.workforce = workforce;
    }

    public void enable(NewYearPlayer player) {
        enabledPlayers.add(player.getId());
        syncPlayer(player);
    }

    public void disable(NewYearPlayer player) {
        enabledPlayers.remove(player.getId());

        Map<UUID, VisualState> owned = states.remove(player.getId());
        if (owned != null) {
            owned.values().forEach(VisualState::remove);
        }
    }

    public void shutdown() {
        states.values().forEach(owned -> owned.values().forEach(VisualState::remove));
        states.clear();
        enabledPlayers.clear();
    }

    private VisualState findState(NewYearPlayer player, UUID elfId) {
        Map<UUID, VisualState> owned = states.get(player.getId());
        return owned == null ? null : owned.get(elfId);
    }

    public void tick() {
        for (Player bukkitPlayer : Bukkit.getOnlinePlayers()) {
            NewYearPlayer player = bukkitPlayer.getBungeePlayer();
            if (player != null && enabledPlayers.contains(player.getId())) {
                syncPlayer(player);
            }
        }
    }

    public boolean isVisibleWorld(NewYearPlayer player, String worldId) {
        return enabledPlayers.contains(player.getId()) && targets.isPlayerInWorld(player, worldId);
    }

    public Optional<ElfWorkTarget> chooseTarget(NewYearPlayer player, ElfWorker worker) {
        VisualState state = findState(player, worker.elf().getId());

        return targets.pickRandomTarget(
                player,
                worker.worldId(),
                worker.section(),
                null,
                excludedTarget(state)
        );
    }

    public boolean assignTarget(
            NewYearPlayer player,
            ElfWorker worker,
            ElfWorkTarget target
    ) {
        if (target == null
                || !targets.isAvailable(player, target)) {
            return false;
        }

        VisualState state = findState(player, worker.elf().getId());

        if (state == null) {
            return false;
        }

        Location approach = findWorkApproach(
                player,
                state.entity.getLocation(),
                target.objectLocation()
        );

        if (approach == null) {
            markFailed(state, target);
            return false;
        }

        state.action = worker.elf().getAction();
        state.target = target;
        state.approach = approach;
        state.depositApproach = null;
        return true;
    }

    public boolean canStartWork(NewYearPlayer player, ElfWorker worker) {
        if (!isVisibleWorld(player, worker.worldId())) {
            return true;
        }

        VisualState state = findState(player, worker.elf().getId());

        return state != null
                && state.target != null
                && targets.isAvailable(player, state.target)
                && state.approach != null
                && state.entity.isNear(state.approach, ARRIVAL_DISTANCE);
    }

    public boolean canStartDelivery(NewYearPlayer player, ElfWorker worker) {
        return canCompleteDelivery(player, worker);
    }

    public boolean canCompleteWork(NewYearPlayer player, ElfWorker worker) {
        if (!isVisibleWorld(player, worker.worldId())) {
            return true;
        }

        VisualState state = findState(player, worker.elf().getId());

        return state != null
                && state.target != null
                && state.approach != null
                && state.entity.isNear(state.approach, ARRIVAL_DISTANCE);
    }

    public boolean canCompleteDelivery(NewYearPlayer player, ElfWorker worker) {
        if (!isVisibleWorld(player, worker.worldId())) {
            return true;
        }

        VisualState state = findState(player, worker.elf().getId());

        return state != null
                && state.depositApproach != null
                && state.entity.isNear(state.depositApproach, ARRIVAL_DISTANCE);
    }

    private void syncPlayer(NewYearPlayer player) {
        Player bukkitPlayer = player.getPlayer();
        if (bukkitPlayer == null || !bukkitPlayer.isOnline()) {
            return;
        }

        Set<UUID> expected = new HashSet<>();
        Map<UUID, VisualState> owned = states.computeIfAbsent(player.getId(), ignored -> new HashMap<>());

        for (ElfLocationConfig location : config.get().getLocations()) {
            String worldId = location.getWorldId();

            for (Map.Entry<ElfSection, ElfSectionConfig> entry : location.getSections().entrySet()) {
                ElfSection section = entry.getKey();
                ElfSectionConfig sectionConfig = entry.getValue();

                if (section == null || sectionConfig == null || !sectionConfig.isEnabled()) {
                    continue;
                }

                for (ElfSlotState slot : workforce.getSlots(player, worldId, section)) {
                    if (!slot.isOccupied()
                            || !workforce.isSlotAvailable(
                            player,
                            slot,
                            sectionConfig
                    )) {
                        continue;
                    }

                    UUID elfId = slot.getElf().getId();

                    Location configuredSpawn = targets.requireSpawn(worldId, section, slot.getIndex());

                    if (!bukkitPlayer.getWorld().equals(configuredSpawn.getWorld())) {
                        continue;
                    }

                    VisualState state = owned.get(elfId);

                    if (state == null) {
                        // The ground scan of a gift elf is done once, when it appears.
                        Location spawn = section == ElfSection.GIFTS
                                ? findGiftSpawn(player, configuredSpawn)
                                : configuredSpawn;

                        if (spawn == null) {
                            continue;
                        }

                        state = createState(player, slot, sectionConfig, spawn);
                        owned.put(elfId, state);
                    }

                    expected.add(elfId);

                    updateState(
                            player,
                            worldId,
                            section,
                            slot,
                            state
                    );

                    state.statusEntity.setLocation(
                            state.entity.getLocation().clone().add(0.0D, STATUS_Y_OFFSET, 0.0D)
                    );
                }
            }
        }

        owned.entrySet().removeIf(entry -> {
            if (expected.contains(entry.getKey())) {
                return false;
            }

            entry.getValue().remove();
            return true;
        });
    }

    public Optional<ElfWorker> findClickedElf(NewYearPlayer player, int entityId) {
        Player bukkitPlayer = player.getPlayer();

        if (bukkitPlayer == null || !enabledPlayers.contains(player.getId())) {
            return Optional.empty();
        }

        for (ElfLocationConfig location : config.get().getLocations()) {
            if (!workforce.isLocationAvailable(player, location)) {
                continue;
            }

            for (Map.Entry<ElfSection, ElfSectionConfig> entry : location.getSections().entrySet()) {
                ElfSection section = entry.getKey();
                ElfSectionConfig sectionConfig = entry.getValue();

                if (section == null || sectionConfig == null || !sectionConfig.isEnabled()) {
                    continue;
                }

                for (ElfSlotState slot : workforce.getSlots(player, location.getWorldId(), section)) {
                    if (!slot.isOccupied() || !workforce.isSlotAvailable(player, slot, sectionConfig)) {
                        continue;
                    }

                    VisualState state = findState(player, slot.getElf().getId());

                    if (state == null || state.entity.getEntityId() != entityId) {
                        continue;
                    }

                    Location elfLocation = state.entity.getLocation();

                    if (!bukkitPlayer.getWorld().equals(elfLocation.getWorld())
                            || bukkitPlayer.getEyeLocation().distanceSquared(elfLocation) > 36) {
                        return Optional.empty();
                    }

                    return Optional.of(new ElfWorker(
                            location.getWorldId(),
                            section,
                            slot,
                            slot.getElf(),
                            sectionConfig
                    ));
                }
            }
        }

        return Optional.empty();
    }

    private VisualState createState(
            NewYearPlayer player,
            ElfSlotState slot,
            ElfSectionConfig sectionConfig,
            Location spawn
    ) {
        ElfEntity entity = new ElfEntity(
                FakeEntityAPI.getInstance(),
                player.getId(),
                spawn,
                sectionConfig.requireSlot(slot.getIndex()).getModelDisplay()
        );

        entity.spawn();
        entity.setAnimation(sectionConfig.getIdleAnimation());

        SimpleFakeLivingEntity statusEntity = new SimpleFakeLivingEntity(
                FakeEntityAPI.getInstance(),
                FakeEntityType.of(EntityType.ARMOR_STAND),
                spawn.clone().add(0.0D, STATUS_Y_OFFSET, 0.0D)
        );

        statusEntity.setVisibility(viewer -> player.getId().equals(viewer.getUniqueId()));
        statusEntity.setInvisible(true);
        statusEntity.setGlowing(true);
        statusEntity.setNoGravity(true);
        statusEntity.setCustomNameVisible(true);
        statusEntity.spawn();

        return new VisualState(entity, statusEntity);
    }

    private void updateState(
            NewYearPlayer player,
            String worldId,
            ElfSection section,
            ElfSlotState slot,
            VisualState state
    ) {
        ElfSectionConfig animations = config.get().requireLocation(worldId).requireSection(section);
        ElfActionState action = slot.getElf().getAction();
        ElfActionState previous = state.action;
        updateStatus(state, section, action, slot.getElf());

        if (section == ElfSection.GIFTS) {
            state.action = action;
            state.entity.stopNavigation();
            state.entity.face(targets.requireDeposit(worldId, section));
            state.entity.setAnimation(action != null && !slot.getElf().isInventoryFull()
                    ? animations.getWorkAnimation() : animations.getIdleAnimation());
            return;
        }

        if (action != previous) {
            boolean keepWorkTarget =
                    previous != null
                            && action != null
                            && isWorkPhase(previous.getType())
                            && isWorkPhase(action.getType())
                            && Objects.equals(
                            previous.getResourceName(),
                            action.getResourceName()
                    );

            boolean keepDeposit =
                    previous != null
                            && action != null
                            && isDeliveryPhase(previous.getType())
                            && isDeliveryPhase(action.getType());

            state.action = action;

            if (!keepWorkTarget) {
                state.target = null;
                state.approach = null;
            }

            if (!keepDeposit) {
                state.depositApproach = null;
            }
        }

        if (action == null) {
            state.entity.stopNavigation();
            state.entity.setAnimation(animations.getIdleAnimation());
            return;
        }

        if (isDeliveryPhase(action.getType())) {
            if (state.depositApproach == null) {
                Location deposit = targets.requireDeposit(worldId, section);

                state.depositApproach = findDepositApproach(player, state.entity.getLocation(), deposit);
            }

            if (state.depositApproach == null) {
                state.entity.stopNavigation();
                state.entity.setAnimation(animations.getIdleAnimation());
                return;
            }

            moveOrWait(state.entity, state.depositApproach, animations);
            return;
        }

        if (!isWorkPhase(action.getType())) {
            state.entity.stopNavigation();
            state.entity.setAnimation(animations.getIdleAnimation());
            return;
        }

        if (state.entity.isNavigationStalled()) {
            markFailed(state, state.target);

            state.entity.stopNavigation();
            state.entity.setAnimation(animations.getIdleAnimation());

            state.target = null;
            state.approach = null;
            return;
        }

        if (state.target == null
                || state.approach == null
                || (action.getType() == ElfActionType.TO_WORK
                && !targets.isAvailable(player, state.target))) {
            state.target = targets.pickRandomTarget(
                    player,
                    worldId,
                    section,
                    action.getResourceName(),
                    excludedTarget(state)
            ).orElse(null);

            state.approach = state.target == null
                    ? null
                    : findWorkApproach(player, state.entity.getLocation(), state.target.objectLocation());
        }

        if (state.approach == null) {
            state.entity.stopNavigation();
            state.entity.setAnimation(animations.getIdleAnimation());
            return;
        }

        if (!state.entity.isNear(state.approach, ARRIVAL_DISTANCE)) {
            state.entity.setAnimation(animations.getWalkAnimation());
            state.entity.navigateTo(state.approach, MOVEMENT_SPEED);
            return;
        }

        state.entity.stopNavigation();

        if (action.getType() == ElfActionType.TO_WORK) {
            state.entity.setAnimation(animations.getIdleAnimation());
            return;
        }

        state.entity.face(state.target.objectLocation());

        state.entity.setAnimation(animations.getWorkAnimation());
    }

    private void updateStatus(VisualState state, ElfSection section, ElfActionState action, ElfState elf) {
        String resource = section == ElfSection.WOOD ? NewYearI18n.ELF_ELF_VISUAL_SERVICE_TO_TREE : NewYearI18n.ELF_ELF_VISUAL_SERVICE_TO_FLOWER;
        String material = section == ElfSection.WOOD ? NewYearI18n.ELF_ELF_VISUAL_SERVICE_WOOD_ACCUSATIVE : NewYearI18n.ELF_ELF_VISUAL_SERVICE_FLOWERS_ACCUSATIVE;

        String status;

        if (section == ElfSection.GIFTS && elf.isInventoryFull()) {
            status = NewYearI18n.ELF_ELF_VISUAL_SERVICE_NO_SPACE;
        } else if (section == ElfSection.GIFTS && elf.isWaitingForMaterials()) {
            status = NewYearI18n.ELF_ELF_VISUAL_SERVICE_NO_MATERIALS;
        } else if (section == ElfSection.GIFTS && action != null) {
            status = NewYearI18n.ELF_ELF_VISUAL_SERVICE_PACKING;
        } else if (action == null) {
            status = NewYearI18n.ELF_ELF_VISUAL_SERVICE_RESTING;
        } else {
            status = switch (action.getType()) {
                case TO_WORK -> SimulatorI18n.of(NewYearI18n.ELF_ELF_VISUAL_SERVICE_GOING_TO, resource);
                case WORK -> SimulatorI18n.of(NewYearI18n.ELF_ELF_VISUAL_SERVICE_HARVESTING, material);
                case TO_DELIVERY -> NewYearI18n.ELF_ELF_VISUAL_SERVICE_CARRYING;
                case DELIVERY -> NewYearI18n.ELF_ELF_VISUAL_SERVICE_DELIVERING;
            };
        }

        if (!status.equals(state.status)) {
            state.status = status;
            state.statusEntity.setCustomName(status);
        }
    }

    private boolean isWorkPhase(ElfActionType type) {
        return type == ElfActionType.TO_WORK || type == ElfActionType.WORK;
    }

    private boolean isDeliveryPhase(ElfActionType type) {
        return type == ElfActionType.TO_DELIVERY || type == ElfActionType.DELIVERY;
    }

    private void moveOrWait(ElfEntity entity, Location destination, ElfSectionConfig animations) {
        if (entity.isNear(destination, ARRIVAL_DISTANCE)) {
            entity.stopNavigation();
            entity.setAnimation(animations.getIdleAnimation());
            return;
        }

        entity.setAnimation(animations.getWalkAnimation());

        entity.navigateTo(destination, MOVEMENT_SPEED);
    }

    private Location findWorkApproach(
            NewYearPlayer player,
            Location from,
            Location object
    ) {
        World world = object.getWorld();

        if (world == null || from.getWorld() == null || !world.equals(from.getWorld())) {
            return null;
        }

        int x = object.getBlockX();
        int y = object.getBlockY();
        int z = object.getBlockZ();

        int[][] horizontalOffsets = {
                {1, 0},
                {-1, 0},
                {0, 1},
                {0, -1}
        };

        int[] verticalOffsets = {0, 1, -1};

        Location best = null;
        double bestDistance = Double.MAX_VALUE;

        for (int dy : verticalOffsets) {
            for (int[] offset : horizontalOffsets) {
                int px = x + offset[0];
                int py = y + dy;
                int pz = z + offset[1];

                if (!isWalkable(player, world, px, py, pz)) {
                    continue;
                }

                Location candidate = new Location(
                        world,
                        px + 0.5D,
                        py,
                        pz + 0.5D
                );

                double towardX = x + 0.5D - candidate.getX();
                double towardZ = z + 0.5D - candidate.getZ();
                double length = Math.hypot(towardX, towardZ);

                if (length > 0.000001D) {
                    candidate.add(
                            towardX / length * WORK_APPROACH_OFFSET,
                            0.0D,
                            towardZ / length * WORK_APPROACH_OFFSET
                    );
                }

                double distance = from.distanceSquared(candidate);

                if (distance < bestDistance) {
                    best = candidate;
                    bestDistance = distance;
                }
            }
        }

        return best;
    }

    private Location findDepositApproach(
            NewYearPlayer player,
            Location from,
            Location deposit
    ) {
        World world = deposit.getWorld();

        if (world == null
                || from.getWorld() == null
                || !world.equals(from.getWorld())) {
            return null;
        }

        int x = deposit.getBlockX();
        int y = deposit.getBlockY();
        int z = deposit.getBlockZ();

        if (isWalkable(player, world, x, y, z)) {
            return new Location(
                    world,
                    x + 0.5D,
                    y,
                    z + 0.5D
            );
        }

        return findWorkApproach(player, from, deposit);
    }

    private ElfWorkTarget excludedTarget(VisualState state) {
        if (state == null || state.failedTarget == null) {
            return null;
        }

        if (System.currentTimeMillis() >= state.failedUntilMillis) {
            state.failedTarget = null;
            state.failedUntilMillis = 0;
            return null;
        }

        return state.failedTarget;
    }

    private void markFailed(VisualState state, ElfWorkTarget target) {
        state.failedTarget = target;
        state.failedUntilMillis = System.currentTimeMillis() + 5_000L;
    }

    public boolean hasNoWorkTarget(NewYearPlayer player, ElfWorker worker) {
        VisualState state = findState(player, worker.elf().getId());

        return state != null && state.target == null;
    }

    public boolean hasLostWorkTarget(NewYearPlayer player, ElfWorker worker) {
        VisualState state = findState(player, worker.elf().getId());

        return state != null && (state.target == null || !targets.isAvailable(player, state.target));
    }

    private Location findGiftSpawn(NewYearPlayer player, Location configuredSpawn) {
        World world = configuredSpawn.getWorld();
        if (world == null) {
            return null;
        }

        int x = configuredSpawn.getBlockX();
        int z = configuredSpawn.getBlockZ();
        for (int y = configuredSpawn.getBlockY(); y > 0; y--) {
            if (isWalkable(player, world, x, y, z)) {
                Location spawn = configuredSpawn.clone();
                spawn.setY(y);
                return spawn;
            }
        }

        return null;
    }

    private boolean isWalkable(NewYearPlayer player, World world, int x, int y, int z) {
        Material feet = blockType(player, world, x, y, z);

        Material head = blockType(player, world, x, y + 1, z);

        Material ground = blockType(player, world, x, y - 1, z);

        return feet != null
                && head != null
                && ground != null
                && !feet.isSolid()
                && !head.isSolid()
                && ground.isSolid();
    }

    @SuppressWarnings("deprecation")
    private Material blockType(NewYearPlayer player, World world, int x, int y, int z) {
        CustomWorldData worldData = player.getWorldData(world.getUID()).orElse(null);

        if (worldData != null) {
            long key = WorldUtils.getBlockKey(x, y, z);

            CustomBlockData custom = worldData.getBlock(key).orElse(null);

            if (custom != null) {
                return Material.getMaterial(custom.getTypeId());
            }
        }

        return world.getBlockAt(x, y, z).getType();
    }

    private static final class VisualState {
        private final ElfEntity entity;
        private Location depositApproach;

        private ElfActionState action;
        private ElfWorkTarget target;
        private Location approach;
        private ElfWorkTarget failedTarget;
        private long failedUntilMillis;
        private String status;

        private final SimpleFakeLivingEntity statusEntity;

        private VisualState(ElfEntity entity, SimpleFakeLivingEntity statusEntity) {
            this.entity = entity;
            this.statusEntity = statusEntity;
        }

        private void remove() {
            entity.remove();
            statusEntity.remove();
        }
    }
}
