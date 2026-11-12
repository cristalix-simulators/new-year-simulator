package dev.jhonnik.newyear.weather;

import dev.jhonnik.newyear.player.NewYearPlayerSettings;
import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.Bean;
import dev.xdark.clientapi.entity.EntityPlayerSP;
import dev.xdark.clientapi.event.lifecycle.GameTickPre;
import dev.xdark.clientapi.particle.Particle;
import dev.xdark.clientapi.util.ParticleType;
import dev.xdark.clientapi.world.World;
import gg.cristalix.enginex.Enginex;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Random;

public final class FallingSnow implements Bean {

    private static final int MAX_PARTICLES = 192;
    private static final int PARTICLES_PER_TICK = 2;
    private static final double RADIUS = 24;

    private final Deque<Particle> particles = new ArrayDeque<>();
    private final Random random = new Random();
    private World world;
    private boolean enabled;
    private boolean active;

    @Override
    public void init() {
        active = true;
        MessageService.registerListener(NewYearPlayerSettings.class, NewYearPlayerSettings.REFRESH_CHANNEL,
                settings -> Enginex.getMinecraft().execute(() -> {
                    if (!active) {
                        return;
                    }
                    enabled = settings != null && settings.isFallingSnow();
                    if (!enabled) {
                        clear();
                    }
                }));
        Enginex.registerEvent(GameTickPre.class, event -> tick());
    }

    private void tick() {
        if (!active) {
            return;
        }
        EntityPlayerSP player = Enginex.getMinecraft().getPlayer();
        World current = player == null ? null : player.getWorld();
        if (world != current) {
            clear();
            world = current;
        }
        if (current == null || !enabled) {
            return;
        }

        particles.removeIf(particle -> !particle.isAlive());
        for (int i = 0; i < PARTICLES_PER_TICK; i++) {
            double angle = random.nextDouble() * Math.PI * 2;
            double distance = Math.sqrt(random.nextDouble()) * RADIUS;
            double x = player.getX() + Math.cos(angle) * distance;
            double y = player.getY() + 12 + random.nextDouble() * 12;
            double z = player.getZ() + Math.sin(angle) * distance;
            if (y >= current.getHeight()
                    || !current.canSeeSky((int) Math.floor(x), (int) Math.floor(y), (int) Math.floor(z))) {
                continue;
            }
            Particle particle = Enginex.getMinecraft().getParticleManager().spawnEffectParticle(
                    ParticleType.SNOW_SHOVEL, x, y, z, 0.02, -0.05, 0.01);
            if (particle != null) {
                if (particles.size() >= MAX_PARTICLES) {
                    particles.removeFirst().setExpired();
                }
                particle.setColor(1, 1, 1, 0.85f);
                particle.multiplyScaleBy(0.5f + random.nextFloat() * 0.4f);
                particle.setMaxAge(60 + random.nextInt(61));
                particles.addLast(particle);
            }
        }
    }

    private void clear() {
        for (Particle particle : particles) {
            particle.setExpired();
        }
        particles.clear();
    }

    @Override
    public void destroy() {
        active = false;
        enabled = false;
        clear();
        world = null;
    }
}
