package dev.jhonnik.newyear.gift.sleigh;

import dev.xdark.clientapi.entity.Entity;
import dev.xdark.clientapi.event.render.OrientCamera;
import dev.xdark.clientapi.opengl.GlStateManager;
import dev.xdark.clientapi.renderer.entity.RenderManager;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.math.V3;

final class SleighFlightCamera {

    private V3 position;
    private float yaw;
    private float pitch;
    private RenderManager overriddenRenderer;
    private float previousViewYaw;
    private float previousViewPitch;

    void orient(OrientCamera event, V3 sleighPosition, float heading, double height, double distance) {
        Entity origin = Enginex.getMinecraft().getRenderViewEntity();
        if (origin == null || event.isCancelled()) {
            position = null;
            return;
        }

        double angle = Math.toRadians(heading);
        position = sleighPosition.add(new V3(Math.sin(angle) * distance, 1.2 + height, -Math.cos(angle) * distance));
        yaw = heading;
        pitch = (float) Math.toDegrees(Math.atan2(height, distance));

        // WorldContext and Minecraft render geometry relative to the interpolated view entity.
        double partial = Enginex.getRenderPartialTicks();
        double originX = origin.getLastX() + (origin.getX() - origin.getLastX()) * partial;
        double originY = origin.getLastY() + (origin.getY() - origin.getLastY()) * partial;
        double originZ = origin.getLastZ() + (origin.getZ() - origin.getLastZ()) * partial;
        event.setCancelled(true);
        GlStateManager.loadIdentity();
        GlStateManager.rotate(pitch, 1, 0, 0);
        GlStateManager.rotate(yaw + 180, 0, 1, 0);
        GlStateManager.translate(originX - position.getX(), originY - position.getY(), originZ - position.getZ());
        Enginex.getMinecraft().getEntityRenderer().getCamera().setPosition(position.getX(), position.getY(), position.getZ());
    }

    void beforeEntities() {
        if (position == null || overriddenRenderer != null) {
            return;
        }
        overriddenRenderer = Enginex.getMinecraft().getEntityRenderManager();
        previousViewYaw = overriddenRenderer.getPlayerViewY();
        previousViewPitch = overriddenRenderer.getPlayerViewX();
        overriddenRenderer.setPlayerViewY(yaw);
        overriddenRenderer.setPlayerViewX(pitch);
    }

    void afterEntities() {
        if (overriddenRenderer == null) {
            return;
        }
        overriddenRenderer.setPlayerViewY(previousViewYaw);
        overriddenRenderer.setPlayerViewX(previousViewPitch);
        overriddenRenderer = null;
    }

    void clear() {
        afterEntities();
        position = null;
    }
}
