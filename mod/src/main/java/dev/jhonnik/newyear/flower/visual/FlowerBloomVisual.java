package dev.jhonnik.newyear.flower.visual;

import dev.jhonnik.newyear.flower.FlowerBloomPayload;
import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.Bean;
import dev.xdark.clientapi.entity.EntityPlayerSP;
import dev.xdark.clientapi.event.lifecycle.GameTickPre;
import dev.xdark.clientapi.particle.Particle;
import dev.xdark.clientapi.util.ParticleType;
import dev.xdark.clientapi.world.World;
import gg.cristalix.enginex.Enginex;

import java.util.UUID;

public final class FlowerBloomVisual implements Bean {

    private final FlowerVisualManager flowers;
    private UUID flowerId;
    private World world;
    private int ticks;
    private boolean active;

    public FlowerBloomVisual(FlowerVisualManager flowers) {
        this.flowers = flowers;
    }

    @Override
    public void init() {
        active = true;
        MessageService.registerListener(FlowerBloomPayload.class, FlowerBloomPayload.CHANNEL,
                payload -> Enginex.getMinecraft().execute(() -> {
                    if (!active) {
                        return;
                    }
                    flowerId = payload.isActive() ? payload.getFlowerId() : null;
                    EntityPlayerSP player = Enginex.getMinecraft().getPlayer();
                    world = player == null ? null : player.getWorld();
        }));
        Enginex.registerEvent(GameTickPre.class, event -> tick());
    }

    private void tick() {
        if (!active) {
            return;
        }
        EntityPlayerSP player = Enginex.getMinecraft().getPlayer();
        if (player == null || player.getWorld() != world) {
            flowerId = null;
            return;
        }
        if (++ticks % 3 != 0 || flowerId == null || Enginex.getScreen() != null) {
            return;
        }
        FlowerVisual flower = flowers.getVisualObject(flowerId);
        if (flower == null) {
            return;
        }

        double[] position = flower.getData().getPosition();
        double[] size = flower.getData().getSize();
        double height = size == null || size.length < 2 ? 1.5 : size[1];
        double width = size == null || size.length < 3 ? 0.6 : Math.max(size[0], size[2]);
        double radius = Math.max(0.25, width * 0.45);
        double time = System.nanoTime() / 1_000_000_000.0;

        for (int i = 0; i < 5; i++) {
            double angle = time * 1.7 + i * Math.PI * 2 / 5;
            double y = position[1] + height * (0.35 + 0.2 * Math.sin(angle * 1.3));
            Particle particle = Enginex.getMinecraft().getParticleManager().spawnEffectParticle(
                    ParticleType.END_ROD,
                    position[0] + Math.cos(angle) * radius,
                    y,
                    position[2] + Math.sin(angle) * radius,
                    0, 0.012, 0);
            if (particle != null) {
                particle.setColor(1.0f, 0.55f, 0.05f, 1.0f);
                particle.multiplyScaleBy(1.4f);
                particle.setMaxAge(14);
            }
        }
    }

    @Override
    public void destroy() {
        active = false;
        flowerId = null;
        world = null;
    }
}
