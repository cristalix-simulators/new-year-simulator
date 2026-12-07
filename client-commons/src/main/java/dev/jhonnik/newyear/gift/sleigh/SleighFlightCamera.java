package dev.jhonnik.newyear.gift.sleigh;

import dev.xdark.clientapi.entity.Entity;
import dev.xdark.clientapi.event.render.OrientCamera;
import dev.xdark.clientapi.opengl.GlStateManager;
import dev.xdark.clientapi.renderer.entity.RenderManager;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.math.V3;

/**
 * The camera that follows a sleigh from behind and above. Where it stands and where it looks are given by the caller,
 * so every flight can have its own: {@code height} above the sleigh, {@code distance} behind it and the height above
 * the sleigh of the point it looks at. The higher the point is, the flatter the view and the lower the sleigh sits on
 * the screen, so more of the way ahead is seen.
 */
public final class SleighFlightCamera {

    /**
     * The camera is this much above the position of the sleigh before the height is added, and the gift delivery
     * looks at this height: it looks straight at the sleigh.
     */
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
        // The game rebuilds the list of visible chunks, and draws the entities of those chunks only, when the view
        // entity moves or turns. The view entity stands still during a flight, so it turns with the camera: otherwise
        // a turn of the sleigh shows chunks without blocks and hides the rider and the pets for a moment.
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
