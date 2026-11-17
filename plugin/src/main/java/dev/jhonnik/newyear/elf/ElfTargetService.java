package dev.jhonnik.newyear.elf;

import dev.jhonnik.newyear.elf.config.ElfConfig;
import dev.jhonnik.newyear.elf.config.ElfLocationConfig;
import dev.jhonnik.newyear.elf.config.ElfSectionConfig;
import dev.jhonnik.newyear.flower.FlowerService;
import dev.jhonnik.newyear.flower.SpawnedFlower;
import dev.jhonnik.newyear.player.NewYearPlayer;
import dev.jhonnik.newyear.tree.Tree;
import dev.jhonnik.newyear.tree.TreeService;
import dev.jhonnik.newyear.tree.config.TreeConfig;
import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.world.SimulatorWorld;
import dev.matswuuu.simulator.world.SimulatorWorldService;
import org.bukkit.Location;
import org.bukkit.World;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ThreadLocalRandom;

public class ElfTargetService {

    private final ConfigSupplier<ElfConfig> elfConfig;
    private final ConfigSupplier<TreeConfig> treeConfig;
    private final SimulatorWorldService worldService;
    private final FlowerService flowerService;
    private final TreeService treeService;

    public ElfTargetService(
            ConfigSupplier<ElfConfig> elfConfig,
            ConfigSupplier<TreeConfig> treeConfig,
            SimulatorWorldService worldService,
            FlowerService flowerService,
            TreeService treeService
    ) {
        this.elfConfig = elfConfig;
        this.treeConfig = treeConfig;
        this.worldService = worldService;
        this.flowerService = flowerService;
        this.treeService = treeService;
    }

    public Location requireSpawn(String worldId, ElfSection section, int slotIndex) {
        ElfSectionConfig sectionConfig = requireSection(worldId, section);
        var slot = sectionConfig.requireSlot(slotIndex);
        return requirePointInWorld(worldId, slot.getSpawnPoint()).clone()
                .add(slot.getSpawnOffsetX(), 0, slot.getSpawnOffsetZ());
    }

    public Location requireDeposit(String worldId, ElfSection section) {
        ElfSectionConfig sectionConfig = requireSection(worldId, section);
        return requirePointInWorld(worldId, sectionConfig.getDepositPoint());
    }

    public Optional<ElfWorkTarget> pickRandomTarget(NewYearPlayer player, String worldId, ElfSection section) {
        ElfSectionConfig sectionConfig = requireSection(worldId, section);

        SimulatorWorld simulatorWorld = requireWorld(worldId);

        World world = simulatorWorld.getMap().getWorld();

        if (world == null) {
            return Optional.empty();
        }

        List<ElfWorkTarget> candidates = switch (section) {
            case FLOWERS -> collectFlowers(player, world, sectionConfig.getResourceLevel());
            case WOOD -> collectTrees(player, world);
            case GIFTS -> new ArrayList<>();
        };

        if (candidates.isEmpty()) {
            return Optional.empty();
        }

        int index = ThreadLocalRandom.current().nextInt(candidates.size());

        return Optional.of(candidates.get(index));
    }

    public Optional<ElfWorkTarget> pickRandomTarget(
            NewYearPlayer player,
            String worldId,
            ElfSection section,
            String resourceName
    ) {
        ElfSectionConfig sectionConfig = requireSection(worldId, section);

        SimulatorWorld simulatorWorld = requireWorld(worldId);

        World world = simulatorWorld.getMap().getWorld();

        if (world == null || resourceName == null || resourceName.isBlank()) {
            return Optional.empty();
        }

        List<ElfWorkTarget> candidates = switch (section) {
            case FLOWERS -> collectFlowers(player, world, sectionConfig.getResourceLevel());
            case WOOD -> collectTrees(player, world);
            case GIFTS -> new ArrayList<>();
        };

        candidates.removeIf(target -> !resourceName.equals(target.resourceName()));

        if (candidates.isEmpty()) {
            return Optional.empty();
        }

        int index = ThreadLocalRandom.current().nextInt(candidates.size());

        return Optional.of(candidates.get(index));
    }

    public Optional<ElfWorkTarget> pickRandomTarget(
            NewYearPlayer player,
            String worldId,
            ElfSection section,
            String resourceName,
            ElfWorkTarget excluded
    ) {
        ElfSectionConfig sectionConfig = requireSection(worldId, section);

        SimulatorWorld simulatorWorld = requireWorld(worldId);

        World world = simulatorWorld.getMap().getWorld();

        if (world == null) {
            return Optional.empty();
        }

        List<ElfWorkTarget> candidates = switch (section) {
            case FLOWERS -> collectFlowers(player, world, sectionConfig.getResourceLevel());
            case WOOD -> collectTrees(player, world);
            case GIFTS -> new ArrayList<>();
        };

        candidates.removeIf(target ->
                (resourceName != null && !resourceName.equals(target.resourceName())) || sameObject(target, excluded));

        if (candidates.isEmpty()) {
            return Optional.empty();
        }

        int index = ThreadLocalRandom.current().nextInt(candidates.size());

        return Optional.of(candidates.get(index));
    }

    private boolean sameObject(
            ElfWorkTarget first,
            ElfWorkTarget second
    ) {
        if (first == null || second == null) {
            return false;
        }

        if (first.section() != second.section()) {
            return false;
        }

        return first.section() == ElfSection.FLOWERS
                ? first.flower() == second.flower()
                : first.tree() == second.tree();
    }

    public boolean isPlayerInWorld(NewYearPlayer player, String worldId) {
        if (player == null || player.getPlayer() == null || !player.getPlayer().isOnline()) {
            return false;
        }

        SimulatorWorld simulatorWorld = requireWorld(worldId);

        World world = simulatorWorld.getMap().getWorld();

        return world != null && world.equals(player.getPlayer().getWorld());
    }

    public boolean isAvailable(NewYearPlayer player, ElfWorkTarget target) {
        if (target == null) {
            return false;
        }

        if (target.section() == ElfSection.FLOWERS) {
            return flowerService.getFlowers(player).stream()
                    .anyMatch(flower ->
                            flower == target.flower()
                                    && flower.isSpawned()
                                    && flower.getDefinition() != null
                                    && target.resourceName().equals(
                                    flower.getDefinition().getName()
                            )
                    );
        }

        return target.tree() != null && target.tree().isSpawned();
    }

    public void validatePoints() {
        for (ElfLocationConfig location : elfConfig.get().getLocations()) {
            String worldId = location.getWorldId();

            for (var entry : location.getSections().entrySet()) {
                ElfSection section = entry.getKey();
                ElfSectionConfig sectionConfig = entry.getValue();

                requireDeposit(worldId, section);

                for (int slotIndex = 0;
                     slotIndex < sectionConfig.getSlots().size();
                     slotIndex++) {
                    requireSpawn(worldId, section, slotIndex);
                }
            }
        }
    }

    private List<ElfWorkTarget> collectFlowers(NewYearPlayer player, World world, int resourceLevel) {
        List<ElfWorkTarget> result = new ArrayList<>();

        for (SpawnedFlower flower : flowerService.getFlowers(player)) {
            if (!flower.isSpawned()
                    || flower.getDefinition() == null
                    || flower.getPoint().level() != resourceLevel
                    || !world.getUID().equals(
                    flower.getPoint().worldId()
            )) {
                continue;
            }

            Location objectLocation = new Location(
                    world,
                    flower.getPoint().x() + 0.5,
                    flower.getPoint().y(),
                    flower.getPoint().z() + 0.5
            );

            result.add(new ElfWorkTarget(
                    ElfSection.FLOWERS,
                    flower.getDefinition().getName(),
                    objectLocation,
                    flower,
                    null
            ));
        }

        return result;
    }

    private List<ElfWorkTarget> collectTrees(NewYearPlayer player, World world) {
        List<ElfWorkTarget> result = new ArrayList<>();

        for (Tree tree : treeService.getTrees(player)) {
            if (!tree.isSpawned() || !world.getUID().equals(tree.getPlacement().position().worldId())) {
                continue;
            }

            var position = tree.getPlacement().position();

            Location objectLocation = new Location(
                    world,
                    position.x() + 0.5,
                    position.y(),
                    position.z() + 0.5
            );

            result.add(new ElfWorkTarget(
                    ElfSection.WOOD,
                    treeConfig.get().getResourceName(),
                    objectLocation,
                    null,
                    tree
            ));
        }

        return result;
    }

    private Location requirePointInWorld(String worldId, String pointName) {
        if (pointName == null || pointName.isBlank()) {
            throw new IllegalStateException(
                    "Elf point is empty: worldId=" + worldId
            );
        }

        SimulatorWorld simulatorWorld = requireWorld(worldId);
        Location location = SimulatorWorldService.requireLocation(List.of(simulatorWorld.getMap()), pointName);

        World expectedWorld = simulatorWorld.getMap().getWorld();

        if (expectedWorld == null
                || location.getWorld() == null
                || !expectedWorld.getUID().equals(location.getWorld().getUID()
        )) {
            throw new IllegalStateException(
                    "Elf point belongs to another world: worldId="
                            + worldId
                            + ", pointName="
                            + pointName
            );
        }

        return location;
    }

    private SimulatorWorld requireWorld(String worldId) {
        return worldService.getWorld(worldId)
                .orElseThrow(() -> new IllegalStateException("Elf world is not configured: " + worldId));
    }

    private ElfSectionConfig requireSection(String worldId, ElfSection section) {
        return elfConfig.get().requireLocation(worldId).requireSection(section);
    }
}
