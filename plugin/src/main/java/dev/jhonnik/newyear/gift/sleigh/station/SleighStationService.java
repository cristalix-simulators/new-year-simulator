package dev.jhonnik.newyear.gift.sleigh.station;

import dev.jhonnik.newyear.gift.delivery.config.GiftDeliveryConfig;
import dev.jhonnik.newyear.gift.sleigh.SleighPayload;
import dev.jhonnik.newyear.gift.sleigh.config.SleighConfig;
import dev.jhonnik.newyear.player.NewYearPlayer;
import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.visual.display.model.ModelDisplay;
import org.bukkit.Location;

public final class SleighStationService {

    private static final double INTERACTION_DISTANCE_SQUARED = 36;
    private final ConfigSupplier<GiftDeliveryConfig> config;

    public SleighStationService(ConfigSupplier<GiftDeliveryConfig> config) {
        this.config = config;
    }

    public Location find(NewYearPlayer player) {
        if (player.getCurrentWorld() == null) {
            return null;
        }
        SleighConfig settings = config.get().getSleigh();
        return player.getCurrentWorld().getMap().getPoint(settings.getStationPoint())
                .map(point -> point.getAdjustedLocation())
                .orElseGet(() -> player.getCurrentWorld().getMap().requirePoint("spawn")
                .getAdjustedLocation().clone().add(4, 0, 0));
    }

    public boolean isNear(NewYearPlayer player) {
        Location location = find(player);
        return location != null && location.getWorld().equals(player.getPlayer().getWorld())
                && location.distanceSquared(player.getPlayer().getLocation()) <= INTERACTION_DISTANCE_SQUARED;
    }

    public void apply(NewYearPlayer player, SleighPayload.View view) {
        Location location = find(player);
        if (location == null || !location.getWorld().equals(player.getPlayer().getWorld())) {
            return;
        }
        SleighConfig settings = config.get().getSleigh();
        ModelDisplay source = settings.getStationModel() == null ? settings.getModel() : settings.getStationModel();
        if (source == null) {
            return;
        }
        ModelDisplay display = source.copy();
        double[] rotation = source.getRotation();

        display.setRotation(new double[] {
            location.getPitch() + component(rotation, 0),
            location.getYaw() + component(rotation, 1),
            component(rotation, 2)
        });

        view.setStation(new double[] {
            location.getX(), location.getY(), location.getZ()
        });
        view.setNearStation(isNear(player));
        view.setStationModel(display);
    }

    private double component(double[] values, int index) {
        return values != null && values.length > index ? values[index] : 0;
    }
}
