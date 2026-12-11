package dev.jhonnik.newyear.gift.sleigh;

import dev.xdark.clientapi.entity.Entity;
import dev.xdark.clientapi.event.render.OrientCamera;
import dev.xdark.clientapi.opengl.GlStateManager;
import dev.xdark.clientapi.renderer.entity.RenderManager;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.math.V3;

/** A chase camera behind and above the sleigh; a higher focus flattens the view and shows more of the way ahead. */
public final class SleighFlightCamera {

    public static final double BASE_HEIGHT = 1.2;

    private V3 position;
    private float yaw;
    private float pitch;
    private RenderManager overriddenRenderer;
    private float previousViewYaw;
    private float previousViewPitch;

    public void orient(OrientCamera event, V3 sleighPosition, float heading, double height, double distance) {
        orient(event, sleighPosition, heading, height, distance, BASE_HEIGHT);
    }

    /**
     * @param focus the height above the sleigh position of the point the camera looks at
     */
    @SuppressWarnings({"deprecation", "removal"}) // the client API has no other setter for the angle of an entity
    public void orient(OrientCamera event, V3 sleighPosition, float heading, double height, double distance,
                       double focus) {
        Entity origin = Enginex.getMinecraft().getRenderViewEntity();
        if (origin == null || event.isCancelled()) {
            position = null;
            return;
        }

        double angle = Math.toRadians(heading);
        position = sleighPosition.add(new V3(Math.sin(angle) * distance, BASE_HEIGHT + height, -Math.cos(angle) * distance));
        yaw = heading;
        pitch = (float) Math.toDegrees(Math.atan2(BASE_HEIGHT + height - focus, distance));

        // WorldContext and Minecraft render geometry relative to the interpolated view entity.
        double partial = Enginex.getRenderPartialTicks();
        double originX = origin.getLastX() + (origin.getX() - origin.getLastX()) * partial;
        double originY = origin.getLastY() + (origin.getY() - origin.getLastY()) * partial;
        double originZ = origin.getLastZ() + (origin.getZ() - origin.getLastZ()) * partial;
        // Visible chunks and their entities are recomputed only when the view entity moves or turns. It stands
        // still in flight, so it has to turn with the camera or a turn shows empty chunks for a moment.
        origin.setAngle(yaw, pitch);
        origin.setPrevRotationPitch(pitch);
        event.setCancelled(true);
        GlStateManager.loadIdentity();
        GlStateManager.rotate(pitch, 1, 0, 0);
        GlStateManager.rotate(yaw + 180, 0, 1, 0);
        GlStateManager.translate(originX - position.getX(), originY - position.getY(), originZ - position.getZ());
        Enginex.getMinecraft().getEntityRenderer().getCamera().setPosition(position.getX(), position.getY(), position.getZ());
    }

    public void beforeEntities() {
        if (position == null || overriddenRenderer != null) {
            return;
        }
        overriddenRenderer = Enginex.getMinecraft().getEntityRenderManager();
        previousViewYaw = overriddenRenderer.getPlayerViewY();
        previousViewPitch = overriddenRenderer.getPlayerViewX();
        overriddenRenderer.setPlayerViewY(yaw);
        overriddenRenderer.setPlayerViewX(pitch);
    }

    public void afterEntities() {
        if (overriddenRenderer == null) {
            return;
        }
        overriddenRenderer.setPlayerViewY(previousViewYaw);
        overriddenRenderer.setPlayerViewX(previousViewPitch);
        overriddenRenderer = null;
    }

    public void clear() {
        afterEntities();
        position = null;
    }
}
