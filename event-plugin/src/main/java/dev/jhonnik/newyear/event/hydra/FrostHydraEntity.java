package dev.jhonnik.newyear.event.hydra;

import dev.matswuuu.fakeentity.FakeEntityAPI;
import dev.matswuuu.fakeentity.entity.FakeEntityType;
import dev.matswuuu.fakeentity.entity.SimpleFakeLivingEntity;
import dev.matswuuu.simulator.util.ModelDisplayUtils;
import dev.matswuuu.simulator.visual.display.model.EntityModelDisplay;
import org.bukkit.Location;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;
import ru.cristalix.core.model.BedrockModelParameters;

import java.util.function.Predicate;

/**
 * A model of the fight: the hydra, a snowman or an elf. It is a fake entity, the server moves it itself and
 * checks the hits of the snowballs against it.
 */
final class FrostHydraEntity {

    private final SimpleFakeLivingEntity entity;

    FrostHydraEntity(EntityModelDisplay model, Location at, String animation, Predicate<Player> visibility) {
        entity = new SimpleFakeLivingEntity(FakeEntityAPI.getInstance(), FakeEntityType.of(EntityType.ARMOR_STAND), at);
        entity.setVisibility(visibility::test);
        entity.setSilent(true);
        entity.setNoGravity(true);
        entity.setHeadYaw(at.getYaw());
        ModelDisplayUtils.applyModel(entity, model);
        setAnimation(animation);
        entity.spawn();
    }

    int getEntityId() {
        return entity.getEntityId();
    }

    void setAnimation(String animation) {
        entity.updateCustomNBT(nbt -> {
            nbt.setString(BedrockModelParameters.ANIMATION, animation);
            return nbt;
        });
    }

    Location getLocation() {
        return entity.getLocation();
    }

    /**
     * Moves the model, turned the way it goes.
     */
    void moveTo(Location to) {
        Location from = entity.getLocation();
        Vector way = to.toVector().subtract(from.toVector()).setY(0);
        Location target = to.clone();
        if (way.lengthSquared() > 1.0E-6) {
            target.setYaw((float) Math.toDegrees(Math.atan2(-way.getX(), way.getZ())));
        }
        entity.setLocation(target);
        entity.setHeadYaw(target.getYaw());
    }

    /**
     * Turns the model where it stands.
     */
    void face(float yaw) {
        Location target = entity.getLocation();
        target.setYaw(yaw);
        entity.setLocation(target);
        entity.setHeadYaw(yaw);
    }

    void remove() {
        entity.remove();
    }

}
