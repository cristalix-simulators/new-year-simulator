package dev.jhonnik.newyear.event.hydra;

import gg.cristalix.wada.Wada;
import gg.cristalix.wada.color.Color;
import gg.cristalix.wada.component.particle.ParticleHandle;
import gg.cristalix.wada.component.particle.data.ParticleEffect;
import gg.cristalix.wada.component.particle.data.SpawnZone;
import gg.cristalix.wada.component.reactiveprogress.data.type.WorldReactiveProgress;
import gg.cristalix.wada.component.worldtext.data.WorldText;
import gg.cristalix.wada.math.V3;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.function.Supplier;

/**
 * Effects of the fight: Wada particles, world texts and bars, sounds and block markers. It remembers the ones that last, so
 * all of them can be removed at once. Where the attacks hit is shown by {@link HydraZones}.
 */
final class HydraFx {

    private static final int RING_POINTS = 28;
    private static final V3 BAR_SIZE = new V3(160, 18);
    private static final double BAR_SCALE = 0.6;
    private static final double LIFT = 0.35;

    private final Supplier<Collection<Player>> viewers;
    private final List<ParticleHandle> handles = new ArrayList<>();
    private final List<WorldText> texts = new ArrayList<>();
    private final List<WorldReactiveProgress> bars = new ArrayList<>();
    private int createdObjects;

    HydraFx(Supplier<Collection<Player>> viewers) {
        this.viewers = viewers;
    }

    private Player[] audience() {
        return viewers.get().toArray(new Player[0]);
    }

    private ParticleHandle keep(ParticleHandle handle) {
        handles.removeIf(old -> !old.isActive());
        handles.add(handle);
        return handle;
    }

    ParticleHandle repeat(ParticleEffect effect, Location center, SpawnZone zone, int periodTicks, int durationTicks) {
        return keep(Wada.get().getParticleManager()
                .repeat(effect, center, zone, 0, periodTicks, durationTicks, audience()));
    }

    /**
     * A ring of particles, shown once.
     */
    void ring(ParticleEffect effect, Location center, double radius) {
        Wada.get().getParticleManager().spawn(effect, center.clone().add(0, LIFT, 0), RING_POINTS,
                SpawnZone.circle(radius), audience());
    }

    void burst(ParticleEffect effect, Location center, int count, double radius) {
        Wada.get().getParticleManager().spawn(effect, center, count, SpawnZone.sphere(radius), audience());
    }

    void line(ParticleEffect effect, Location from, Location to, int count) {
        Wada.get().getParticleManager().spawn(effect, from, count, SpawnZone.line(to), audience());
    }

    void sound(Location at, Sound sound, float volume, float pitch) {
        for (Player player : viewers.get()) {
            player.playSound(at, sound, volume, pitch);
        }
    }

    WorldText text(String value, Location at, double scale) {
        WorldText text = WorldText.builder()
                .text(value)
                .location(at)
                .scale(scale)
                .renderDistance(96)
                .lookAtPlayerX(true)
                .shadow(true)
                .showThroughBlocks(true)
                .key("frost-hydra-" + createdObjects++)
                .whoCanViewPlayer(viewers.get())
                .build();
        Wada.get().getWorldTextManager().add(text);
        texts.add(text);
        return text;
    }

    void setText(WorldText text, String value) {
        if (!value.equals(text.getText())) {
            Wada.get().getWorldTextManager().setText(text, value);
        }
    }

    void moveText(WorldText text, Location at) {
        Wada.get().getWorldTextManager().setLocation(text, at);
    }

    void removeText(WorldText text) {
        if (texts.remove(text)) {
            Wada.get().getWorldTextManager().remove(text);
        }
    }

    /**
     * A progress bar in the world that turns to the player who looks at it.
     *
     * @param part the filled part, 0 to 1
     */
    WorldReactiveProgress bar(Location at, double part, Color color) {
        WorldReactiveProgress bar = WorldReactiveProgress.builder()
                .location(level(at))
                .size(BAR_SIZE)
                .scale(BAR_SCALE)
                .small(true)
                .color(color)
                .currentProgress(part)
                .maxProgress(1)
                .lookAtPlayer(true)
                .adjustForTimer(false)
                .progressAnimated(false)
                .key("frost-hydra-" + createdObjects++)
                .whoCanViewPlayer(viewers.get())
                .build();
        Wada.get().getReactiveProgressManager().add(bar);
        bars.add(bar);
        return bar;
    }

    void setBar(WorldReactiveProgress bar, double part) {
        if (bar.getCurrentProgress() != part) {
            Wada.get().getReactiveProgressManager().setCurrentProgress(bar, part);
        }
    }

    /**
     * The bar turns to the player on its own, the way the model it floats over is turned must not tilt it.
     */
    private static Location level(Location at) {
        Location level = at.clone();
        level.setYaw(0);
        level.setPitch(0);
        return level;
    }

    void moveBar(WorldReactiveProgress bar, Location at) {
        Wada.get().getReactiveProgressManager().setLocation(bar, level(at));
    }

    void removeBar(WorldReactiveProgress bar) {
        if (bars.remove(bar)) {
            Wada.get().getReactiveProgressManager().remove(bar);
        }
    }

    /**
     * A block that hangs at a place: the head of an invisible marker armor stand.
     */
    static ArmorStand marker(Location at, Material block, boolean glowing) {
        ArmorStand stand = at.getWorld().spawn(at, ArmorStand.class);
        stand.setVisible(false);
        stand.setGravity(false);
        stand.setMarker(true);
        stand.setGlowing(glowing);
        stand.setHelmet(new ItemStack(block));
        return stand;
    }

    void clear() {
        for (ParticleHandle handle : handles) {
            if (handle.isActive()) {
                handle.stop();
            }
        }
        handles.clear();
        texts.forEach(text -> Wada.get().getWorldTextManager().remove(text));
        texts.clear();
        bars.forEach(bar -> Wada.get().getReactiveProgressManager().remove(bar));
        bars.clear();
    }

}
