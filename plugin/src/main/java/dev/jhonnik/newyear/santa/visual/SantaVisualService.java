package dev.jhonnik.newyear.santa.visual;

import dev.jhonnik.newyear.santa.*;
import dev.matswuuu.simulator.util.MessageUtils;
import dev.matswuuu.simulator.visual.VisualObjectService;
import dev.matswuuu.simulator.visual.display.model.ModelDisplay;
import org.bukkit.Location;

import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public final class SantaVisualService {

    private final SantaService santaService;
    private final VisualObjectService visualObjectService;

    private final Map<String, SantaVisualObject> objects = new LinkedHashMap<>();

    public SantaVisualService(SantaService santaService, VisualObjectService visualObjectService) {
        this.santaService = santaService;
        this.visualObjectService = visualObjectService;
    }

    public void tick() {
        long now = System.currentTimeMillis();
        Set<String> actual = new HashSet<>();

        for (SantaBag bag : santaService.getBags()) {
            String key = "bag:" + bag.getWorldId();
            actual.add(key);

            Location location = bag.getLocation();
            var settings = bag.getConfig().getBag();

            SantaVisualData data = base(
                    SantaVisualKind.BAG,
                    bag.getWorldId(),
                    settings.getModelDisplay(),
                    location
            );

            double progress = bag.getProgressFraction();

            data.setInteractionDistance(settings.getInteractionDistance());

            data.setModelScale(settings.getMinScale() + (settings.getMaxScale() - settings.getMinScale()) * progress);

            data.setModelVisible(
                    bag.getPhase() == SantaEventPhase.COLLECTING || bag.getPhase() == SantaEventPhase.LAUNCHING
            );

            data.setPhase(bag.getPhase());
            data.setProgress(bag.getProgress());
            data.setTarget(bag.getTarget());
            boolean growing = bag.getPhase() == SantaEventPhase.COLLECTING || bag.getPhase() == SantaEventPhase.LAUNCHING;

            data.setProgressOffsetY(
                    settings.getProgressOffsetY() * (growing ? data.getModelScale() : 1)
            );

            data.setRemainingPhaseMillis(Math.max(0, bag.getPhaseEndsAt() - now));

            data.setPhaseDurationMillis(
                    bag.getPhase() == SantaEventPhase.COOLDOWN ? settings.getRespawnDelay().toMillis() : 0
            );

            sync(key, location, data, null);
        }

        for (SantaFlight flight : santaService.getFlights()) {
            SantaBag bag = flight.getBag();
            String key = "sleigh:" + bag.getWorldId();
            actual.add(key);

            Location position = flight.getPosition();

            SantaVisualData data = base(
                    SantaVisualKind.SLEIGH,
                    bag.getWorldId(),
                    bag.getConfig().getFlight().getModelDisplay(),
                    position
            );

            Location target = flight.getSegmentEnd();

            if (target != null) {
                data.setTargetPosition(MessageUtils.toArray(target));
                data.setRemainingMovementMillis(Math.max(0, flight.getSegmentEndsAt() - now));
                data.setPathPoints(flight.getPathPoints());
                data.setPathProgress(flight.getPathProgress());
            }

            sync(key, position, data, null);
        }

        for (SantaDrop drop : santaService.getDrops()) {
            String key = "drop:" + drop.getId();
            actual.add(key);

            Location start = drop.getStartLocation();
            Location landing = drop.getLandingLocation();

            double progress = Math.max(
                    0,
                    Math.min(1.0, (double) (now - drop.getSpawnedAt()) / (drop.getLandsAt() - drop.getSpawnedAt()))
            );

            Location position = start.clone().add(
                    (landing.getX() - start.getX()) * progress,
                    (landing.getY() - start.getY()) * progress,
                    (landing.getZ() - start.getZ()) * progress
            );

            SantaVisualData data = base(
                    SantaVisualKind.DROP,
                    drop.getWorldId(),
                    drop.getConfig().getModelDisplay(),
                    position
            );

            data.setDropId(drop.getId());
            data.setTargetPosition(MessageUtils.toArray(landing));
            data.setRemainingMovementMillis(Math.max(0, drop.getLandsAt() - now));

            sync(key, position, data, drop.getOwnerId());
        }

        Iterator<Map.Entry<String, SantaVisualObject>> iterator = objects.entrySet().iterator();

        while (iterator.hasNext()) {
            Map.Entry<String, SantaVisualObject> entry = iterator.next();

            if (actual.contains(entry.getKey())) {
                continue;
            }

            visualObjectService.removeVisualObjects(entry.getValue());
            iterator.remove();
        }
    }

    private SantaVisualData base(SantaVisualKind kind, String worldId, ModelDisplay display, Location position) {
        SantaVisualData data = new SantaVisualData();

        data.setKind(kind);
        data.setWorldId(worldId);
        data.setModelDisplay(display);
        data.setPosition(MessageUtils.toArray(position));
        data.setTargetPosition(MessageUtils.toArray(position));
        data.setRotation(new double[]{0, position.getYaw(), 0});
        data.setModelScale(1);
        data.setModelVisible(true);

        return data;
    }

    private void sync(String key, Location location, SantaVisualData data, UUID ownerId) {
        SantaVisualObject object = objects.get(key);

        if (object == null) {
            object = new SantaVisualObject(location, data, ownerId);
            objects.put(key, object);

            visualObjectService.addVisualObjects(object);
            return;
        }

        boolean chunkChanged =
                !object.getWorldId().equals(location.getWorld().getUID())
                        || (object.getLocation().getBlockX() >> 4)
                        != (location.getBlockX() >> 4)
                        || (object.getLocation().getBlockZ() >> 4)
                        != (location.getBlockZ() >> 4);

        if (chunkChanged) {
            object.applyData(data);
            visualObjectService.moveObject(object, location);
            return;
        }

        if (object.hasSameData(data)) {
            return;
        }

        object.setLocation(location);
        object.applyData(data);

        visualObjectService.updateVisualObjects(object);
    }
}