package dev.jhonnik.newyear.tree.structure;

import dev.jhonnik.newyear.tree.config.TreeConfig;
import dev.jhonnik.newyear.tree.config.TreeDefinition;
import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.world.CustomBlockData;
import dev.matswuuu.simulator.world.SimulatorWorld;
import dev.matswuuu.simulator.world.SimulatorWorldService;
import dev.matswuuu.world.BaseWorld;
import dev.matswuuu.world.WorldPoint;
import dev.matswuuu.world.zone.Cube;
import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

@Slf4j
public class TreePlacementService {

    private final List<TreePlacement> placements = new ArrayList<>();

    private final SimulatorWorldService worldService;
    private final TreeStructureFactory structureFactory;
    private final ConfigSupplier<TreeConfig> treeConfig;

    public TreePlacementService(
            SimulatorWorldService worldService,
            TreeStructureFactory structureFactory,
            ConfigSupplier<TreeConfig> treeConfig
    ) {
        this.worldService = worldService;
        this.structureFactory = structureFactory;
        this.treeConfig = treeConfig;

        loadPlacements();
    }

    private void loadPlacements() {
        TreeConfig config = treeConfig.get();

        for (SimulatorWorld simulatorWorld : worldService.getWorlds()) {
            int loadedCount = loadPlacements(simulatorWorld, config);

            log.info(
                    "Loaded tree placements. world={}, count={}",
                    simulatorWorld.getId(),
                    loadedCount
            );
        }
    }

    private int loadPlacements(SimulatorWorld simulatorWorld, TreeConfig config) {
        BaseWorld map = simulatorWorld.getMap();
        int loadedCount = 0;

        for (Cube cube : map.getCubes()) {
            String treeName = cube.getName();

            if (!treeName.startsWith(config.getSchematicPrefix())) {
                continue;
            }

            TreeDefinition definition = config.requireDefinition(treeName);
            String pointName = treeName + config.getPlacementPointSuffix();
            List<WorldPoint> points = map.getPoints(pointName);

            WorldPoint sourcePoint = findSourcePoint(cube, points);
            TreeStructure structure = structureFactory.create(cube, sourcePoint);

            for (WorldPoint point : points) {
                if (point.equals(sourcePoint)) {
                    continue;
                }

                List<CustomBlockData> blocks = structure.placeAt(point);

                placements.add(new TreePlacement(
                        simulatorWorld.getId(),
                        TreePosition.from(point),
                        definition,
                        blocks
                ));

                loadedCount++;
            }
        }

        return loadedCount;
    }

    private WorldPoint findSourcePoint(Cube cube, List<WorldPoint> points) {
        List<WorldPoint> sourcePoints = points.stream()
                .filter(point -> point.getTag() != null)
                .filter(point -> point.getTag().trim().equals("0 1 0"))
                .toList();

        if (sourcePoints.size() != 1) {
            throw new IllegalStateException(
                    "Tree cube '" + cube.getName()
                            + "' must have exactly one source point with tag '0 1 0', found "
                            + sourcePoints.size()
            );
        }

        return sourcePoints.getFirst();
    }

    public Collection<TreePlacement> getPlacements() {
        return List.copyOf(placements);
    }
}