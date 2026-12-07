package dev.jhonnik.newyear.event.hydra;

import dev.jhonnik.newyear.event.common.HudAnchor;
import dev.jhonnik.newyear.i18n.NewYearI18n;
import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.xdark.clientapi.entity.Entity;
import dev.xdark.clientapi.entity.EntityPlayerSP;
import dev.xdark.clientapi.event.render.EntitiesRenderPost;
import dev.xdark.clientapi.math.AxisAlignedBB;
import dev.xdark.clientapi.opengl.GlStateManager;
import dev.xdark.clientapi.render.BufferBuilder;
import dev.xdark.clientapi.render.DefaultVertexFormats;
import dev.xdark.clientapi.render.Tessellator;
import dev.xdark.clientapi.world.World;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.color.Color;
import gg.cristalix.enginex.color.palette.Palette;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;
import gg.cristalix.enginex.util.EntityUtil;
import gg.cristalix.enginex.util.TextUtil;
import org.lwjgl.opengl.GL11;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.DoubleSupplier;

/**
 * The zones of the attacks of the hydra, drawn on the floor of the world, and the line under the crosshair that tells
 * the player what to do about them. Every color has one meaning: orange is being aimed, red hits when its fill reaches
 * the border, pink is a wave to jump over, green is safe, purple pulls, blue slows.
 */
final class FrostHydraZones {

    private static final int AIM_COLOR = Palette.ORANGE_LIGHT.getDecimal(0);
    private static final int STRIKE_COLOR = Palette.RED.getDecimal(0);
    private static final int FLASH_COLOR = Palette.WHITE.getDecimal(0);
    private static final int WAVE_COLOR = Palette.PINK_LIGHT.getDecimal(0);
    private static final int SAFE_COLOR = Palette.GREEN_LIGHT.getDecimal(0);
    private static final int PULL_COLOR = Palette.PURPLE_LIGHT.getDecimal(0);
    private static final int SLOW_COLOR = Palette.CYAN_LIGHT.getDecimal(0);

    private static final int MAP_FILL = 0x44000000;
    private static final int MAP_EDGE = 0xE6000000;

    private static final long FLASH_MILLIS = 250;
    /**
     * Slowing ice fades in and out, so it does not pop in and out.
     */
    private static final long SLOW_GROW_MILLIS = 350;
    private static final long SLOW_FADE_MILLIS = 600;
    private static final double BORDER = 0.22;
    private static final double LIFT = 0.06;
    private static final double SEGMENTS_PER_BLOCK = 7;
    private static final int MIN_SEGMENTS = 24;
    private static final int MAX_SEGMENTS = 160;
    private static final int PULL_RINGS = 3;
    private static final long PULL_PERIOD = 1200;
    /**
     * A wave is announced when it reaches the player within this many seconds.
     */
    private static final double JUMP_WARNING_SECONDS = 0.9;
    /**
     * The floor is looked for this far below the height of a zone and not higher than this above it, so a zone does not
     * climb on walls. It is remembered for cells of half a block.
     */
    private static final double FLOOR_DOWN = 4;
    private static final double FLOOR_UP = 1.6;
    private static final double FLOOR_CELL = 0.5;
    private static final double PROBE = 0.01;
    private static final double COVER_START = 0.4;
    private static final double COVER_STEP = 0.25;
    private static final double CHEST_HEIGHT = 1.2;
    private static final double HINT_GAP = 12;
    private static final double HINT_SCALE = 1.5;

    /**
     * What the player has to do, the most urgent first.
     */
    private enum Hint {
        LANTERN(NewYearI18n.FROST_HYDRA_HINT_LANTERN, AbstractMenu.SUCCESS_HOVER),
        JUMP(NewYearI18n.FROST_HYDRA_HINT_JUMP, AbstractMenu.DANGER_HOVER),
        DODGE(NewYearI18n.FROST_HYDRA_HINT_DODGE, AbstractMenu.DANGER_HOVER),
        MOUTH(NewYearI18n.FROST_HYDRA_HINT_MOUTH, AbstractMenu.DANGER_HOVER),
        PULL(NewYearI18n.FROST_HYDRA_HINT_PULL, AbstractMenu.ACCENT_HOVER);

        private final String key;
        private final Color color;

        Hint(String key, Color color) {
            this.key = key;
            this.color = color;
        }
    }

    private static final class Shown {

        private final FrostHydraPayload.Zone zone;
        private final long receivedAt = System.currentTimeMillis();

        private Shown(FrostHydraPayload.Zone zone) {
            this.zone = zone;
        }
    }

    /**
     * Where a zone is now: the middle of a circle or the start and the end of a line.
     */
    private static final class Place {

        private double x;
        private double y;
        private double z;
        private double toX;
        private double toZ;
    }

    private final Map<Integer, Shown> zones = new LinkedHashMap<>();
    private final Map<Long, Double> floors = new HashMap<>();
    private final List<AxisAlignedBB> boxes = new ArrayList<>();
    private final Place place = new Place();
    private final DoubleSupplier hydraYaw;
    private final DoubleSupplier hintTop;
    private final HudAnchor hintRoot = new HudAnchor(Relative.TOP, 0, 0);
    private final Text hintText = new Text()
            .setScale(HINT_SCALE)
            .setOriginAndAlign(Relative.TOP);

    private World world;
    private BufferBuilder buffer;
    private double cameraX;
    private double cameraY;
    private double cameraZ;

    /**
     * @param hydraYaw where the model of the hydra looks right now
     * @param hintTop  where the HUD of the hydra ends, the hint stands right under it
     */
    FrostHydraZones(DoubleSupplier hydraYaw, DoubleSupplier hintTop) {
        this.hydraYaw = hydraYaw;
        this.hintTop = hintTop;
    }

    void init() {
        hintRoot.addChild(hintText);
        hintRoot.attach();
        Enginex.registerEvent(EntitiesRenderPost.class, event -> render());
    }

    void apply(FrostHydraPayload.Zone zone) {
        if (zone.isRemoved()) {
            zones.remove(zone.getId());
        } else {
            zones.put(zone.getId(), new Shown(zone));
        }
    }

    void clear() {
        zones.clear();
        floors.clear();
        hintRoot.setShown(false);
    }

    /**
     * Every tick: the most urgent thing about the zones the player is in.
     *
     * @param frozen whether the player is an ice block and can do nothing
     */
    void tick(boolean frozen) {
        EntityPlayerSP player = Enginex.getMinecraft().getPlayer();
        long now = System.currentTimeMillis();
        zones.values().removeIf(shown -> now - shown.receivedAt >= shown.zone.getLastsFor());
        Hint hint = player == null || frozen || !updateWorld() ? null : hint(player, now);
        hintRoot.setShown(hint != null);
        if (hint != null) {
            hintText.setValue(TextUtil.getLocalizedText(hint.key));
            hintText.setColor(hint.color);
            hintRoot.setPosY(hintTop.getAsDouble() + HINT_GAP);
        }
    }

    private Hint hint(EntityPlayerSP player, long now) {
        Hint best = null;
        boolean gathering = false;
        boolean safe = false;
        for (Shown shown : zones.values()) {
            FrostHydraPayload.Zone zone = shown.zone;
            locate(zone, 1);
            Hint found = null;
            switch (zone.getKind()) {
                case FrostHydraPayload.ZONE_SAFE:
                    gathering = true;
                    safe |= contains(zone, player.getX(), player.getZ());
                    break;
                case FrostHydraPayload.ZONE_WAVE:
                    double ahead = Math.hypot(player.getX() - place.x, player.getZ() - place.z)
                            - waveRadius(shown, now);
                    if (ahead > -zone.getSize() / 2 && ahead < zone.getSpeed() * JUMP_WARNING_SECONDS) {
                        found = covered(zone, player) ? null : Hint.JUMP;
                    }
                    break;
                case FrostHydraPayload.ZONE_STRIKE:
                    if (contains(zone, player.getX(), player.getZ())) {
                        found = covered(zone, player) ? null : zone.isAnchored() ? Hint.MOUTH : Hint.DODGE;
                    }
                    break;
                case FrostHydraPayload.ZONE_PULL:
                    if (contains(zone, player.getX(), player.getZ())) {
                        found = covered(zone, player) ? null : Hint.PULL;
                    }
                    break;
                default:
                    break;
            }
            if (found != null && (best == null || found.ordinal() < best.ordinal())) {
                best = found;
            }
        }
        return gathering && !safe ? Hint.LANTERN : best;
    }

    private boolean contains(FrostHydraPayload.Zone zone, double x, double z) {
        if (!zone.isLine()) {
            return Math.hypot(x - place.x, z - place.z) <= zone.getSize();
        }
        double dx = place.toX - place.x;
        double dz = place.toZ - place.z;
        double length = dx * dx + dz * dz;
        double part = length == 0 ? 0
                : Math.max(0, Math.min(1, ((x - place.x) * dx + (z - place.z) * dz) / length));
        return Math.hypot(x - place.x - dx * part, z - place.z - dz * part) <= zone.getSize() / 2;
    }

    /**
     * The same as on the server: a wall at the height of the chest, close to the player on the way to the source.
     */
    private boolean covered(FrostHydraPayload.Zone zone, EntityPlayerSP player) {
        if (!zone.isCoverable()) {
            return false;
        }
        double dx = (zone.isAnchored() ? place.x : zone.getSourceX()) - player.getX();
        double dz = (zone.isAnchored() ? place.z : zone.getSourceZ()) - player.getZ();
        double distance = Math.hypot(dx, dz);
        double reach = Math.min(zone.getCoverReach(), distance);
        double y = player.getY() + CHEST_HEIGHT;
        for (double along = COVER_START; along < reach; along += COVER_STEP) {
            double x = player.getX() + dx / distance * along;
            double z = player.getZ() + dz / distance * along;
            boxes.clear();
            world.getCollisionBoxes(player, AxisAlignedBB.of(x - PROBE, y - PROBE, z - PROBE,
                    x + PROBE, y + PROBE, z + PROBE), false, boxes);
            if (!boxes.isEmpty()) {
                return true;
            }
        }
        return false;
    }

    private boolean updateWorld() {
        World current = Enginex.getMinecraft().getWorld();
        if (current != world) {
            world = current;
            floors.clear();
        }
        return world != null;
    }

    private void locate(FrostHydraPayload.Zone zone, double partial) {
        place.x = zone.getX();
        place.y = zone.getY();
        place.z = zone.getZ();
        place.toX = zone.getToX();
        place.toZ = zone.getToZ();
        if (zone.isFollows()) {
            Entity followed = world.getEntity(zone.getEntityId());
            if (followed != null) {
                V3 at = new V3(EntityUtil.interpolateEntityPosition(followed, partial));
                place.x = at.getX();
                place.y = at.getY();
                place.z = at.getZ();
            }
        }
        if (!zone.isAnchored()) {
            return;
        }
        double radians = Math.toRadians(hydraYaw.getAsDouble());
        double forwardX = -Math.sin(radians);
        double forwardZ = Math.cos(radians);
        double leftX = Math.cos(radians);
        double leftZ = Math.sin(radians);
        double offsetX = leftX * zone.getHeadLeft() + forwardX * zone.getHeadForward();
        double offsetZ = leftZ * zone.getHeadLeft() + forwardZ * zone.getHeadForward();
        place.x = zone.getX() + offsetX;
        place.z = zone.getZ() + offsetZ;
        if (zone.isLine()) {
            // To the edge of the circle of the arena around the hydra.
            double along = offsetX * forwardX + offsetZ * forwardZ;
            double outside = offsetX * offsetX + offsetZ * offsetZ - zone.getReach() * zone.getReach();
            double length = -along + Math.sqrt(Math.max(0, along * along - outside));
            place.toX = place.x + forwardX * length;
            place.toZ = place.z + forwardZ * length;
        }
    }

    private double floor(double x, double z) {
        long cellX = Math.round(x / FLOOR_CELL);
        long cellZ = Math.round(z / FLOOR_CELL);
        long cellY = Math.round(place.y);
        long key = (cellX & 0xFFFFFF) << 40 | (cellZ & 0xFFFFFF) << 16 | (cellY & 0xFFFF);
        Double known = floors.get(key);
        if (known != null) {
            return known;
        }
        double px = cellX * FLOOR_CELL;
        double pz = cellZ * FLOOR_CELL;
        boxes.clear();
        world.getCollisionBoxes(Enginex.getMinecraft().getPlayer(), AxisAlignedBB.of(
                px - PROBE, cellY - FLOOR_DOWN, pz - PROBE, px + PROBE, cellY + FLOOR_UP, pz + PROBE), false, boxes);
        double top = -Double.MAX_VALUE;
        for (AxisAlignedBB box : boxes) {
            if (box.getMaxY() <= cellY + FLOOR_UP) {
                top = Math.max(top, box.getMaxY());
            }
        }
        double result = top == -Double.MAX_VALUE ? place.y : top;
        floors.put(key, result);
        return result;
    }

    private static double waveRadius(Shown shown, long now) {
        return shown.zone.getRadius() + shown.zone.getSpeed() * (now - shown.receivedAt) / 1000.0;
    }

    /**
     * The zones as they are right now, with the colors of the floor.
     */
    void paint(ZonePainter painter) {
        if (zones.isEmpty() || !updateWorld()) {
            return;
        }
        long now = System.currentTimeMillis();
        for (Shown shown : zones.values()) {
            FrostHydraPayload.Zone zone = shown.zone;
            locate(zone, 1);
            switch (zone.getKind()) {
                case FrostHydraPayload.ZONE_STRIKE:
                    paintArea(painter, zone, STRIKE_COLOR | MAP_FILL, STRIKE_COLOR | MAP_EDGE);
                    break;
                case FrostHydraPayload.ZONE_AIM:
                    paintArea(painter, zone, AIM_COLOR | MAP_FILL, AIM_COLOR | MAP_EDGE);
                    break;
                case FrostHydraPayload.ZONE_SAFE:
                    paintArea(painter, zone, SAFE_COLOR | MAP_FILL, SAFE_COLOR | MAP_EDGE);
                    break;
                case FrostHydraPayload.ZONE_SLOW:
                    paintArea(painter, zone, SLOW_COLOR | MAP_FILL, SLOW_COLOR | MAP_EDGE);
                    break;
                case FrostHydraPayload.ZONE_PULL:
                    paintArea(painter, zone, PULL_COLOR | MAP_FILL, PULL_COLOR | MAP_EDGE);
                    break;
                case FrostHydraPayload.ZONE_WAVE:
                    painter.zoneCircle(place.x, place.z, waveRadius(shown, now), WAVE_COLOR | MAP_EDGE);
                    break;
                default:
                    break;
            }
        }
    }

    private void paintArea(ZonePainter painter, FrostHydraPayload.Zone zone, int fill, int edge) {
        if (zone.isLine()) {
            painter.zoneStrip(place.x, place.z, place.toX, place.toZ, zone.getSize(), fill);
        } else {
            painter.zoneDisc(place.x, place.z, zone.getSize(), fill);
            painter.zoneCircle(place.x, place.z, zone.getSize(), edge);
        }
    }

    private void render() {
        Entity view = Enginex.getMinecraft().getRenderViewEntity();
        if (zones.isEmpty() || view == null || Enginex.getMinecraft().getPlayer() == null || !updateWorld()) {
            return;
        }
        double partialTicks = Enginex.getRenderPartialTicks();
        V3 camera = new V3(EntityUtil.interpolateEntityPosition(view, partialTicks));
        cameraX = camera.getX();
        cameraY = camera.getY();
        cameraZ = camera.getZ();
        long now = System.currentTimeMillis();

        GlStateManager.pushMatrix();
        GlStateManager.disableTexture2D();
        GlStateManager.disableLighting();
        GlStateManager.disableCull();
        GlStateManager.disableAlpha();
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, GL11.GL_ONE, GL11.GL_ZERO);
        GlStateManager.depthMask(false);
        GlStateManager.shadeModel(GL11.GL_SMOOTH);
        Enginex.getMinecraft().getEntityRenderer().disableLightmap();

        Tessellator tessellator = Enginex.getTessellator();
        buffer = tessellator.getBufferBuilder();
        buffer.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);
        for (Shown shown : zones.values()) {
            locate(shown.zone, partialTicks);
            draw(shown, now);
        }
        tessellator.draw();

        Enginex.getMinecraft().getEntityRenderer().enableLightmap();
        GlStateManager.shadeModel(GL11.GL_FLAT);
        GlStateManager.depthMask(true);
        GlStateManager.disableBlend();
        GlStateManager.enableAlpha();
        GlStateManager.enableCull();
        GlStateManager.enableLighting();
        GlStateManager.enableTexture2D();
        GlStateManager.color(1, 1, 1, 1);
        GlStateManager.popMatrix();
    }

    private void draw(Shown shown, long now) {
        FrostHydraPayload.Zone zone = shown.zone;
        long passed = now - shown.receivedAt;
        switch (zone.getKind()) {
            case FrostHydraPayload.ZONE_STRIKE:
                long left = zone.getImpactIn() - passed;
                if (zone.getImpactIn() > 0) {
                    double progress = Math.max(0, Math.min(1, (double) passed / zone.getImpactIn()));
                    int border = left < FLASH_MILLIS ? FLASH_COLOR : STRIKE_COLOR;
                    area(zone, 1, STRIKE_COLOR, 0.2);
                    area(zone, progress, STRIKE_COLOR, 0.45);
                    outline(zone, border, 0.95, 0.8);
                } else {
                    double pulse = 0.35 + 0.15 * Math.sin(now / 90.0);
                    area(zone, 1, STRIKE_COLOR, pulse);
                    outline(zone, STRIKE_COLOR, 0.95, 0.8);
                }
                break;
            case FrostHydraPayload.ZONE_AIM:
                area(zone, 1, AIM_COLOR, 0.16);
                outline(zone, AIM_COLOR, 0.9, 0.4);
                break;
            case FrostHydraPayload.ZONE_SAFE:
                area(zone, 1, SAFE_COLOR, 0.35);
                outline(zone, SAFE_COLOR, 0.95, 4);
                break;
            case FrostHydraPayload.ZONE_SLOW:
                double grown = Math.min(1, (double) passed / SLOW_GROW_MILLIS);
                double faded = Math.max(0, Math.min(1, (double) (zone.getLastsFor() - passed) / SLOW_FADE_MILLIS));
                double shownPart = Math.min(grown, faded);
                area(zone, 1, SLOW_COLOR, 0.22 * shownPart);
                outline(zone, SLOW_COLOR, 0.6 * shownPart, 0);
                break;
            case FrostHydraPayload.ZONE_PULL:
                area(zone, 1, PULL_COLOR, 0.1);
                outline(zone, PULL_COLOR, 0.9, 0.5);
                // Rings that run into the mouth show where it pulls.
                for (int i = 0; i < PULL_RINGS; i++) {
                    double part = 1 - ((double) (passed % PULL_PERIOD) / PULL_PERIOD + i) / PULL_RINGS;
                    ring(zone.getSize() * part, 0.35, PULL_COLOR, 0.55);
                }
                break;
            case FrostHydraPayload.ZONE_WAVE:
                double radius = waveRadius(shown, now);
                ring(radius + zone.getSize() / 2, zone.getSize(), WAVE_COLOR, 0.5);
                wall(radius, WAVE_COLOR, 0.85, 0.9);
                break;
            default:
                break;
        }
    }

    /**
     * The inside of a zone: a circle that grows from the middle, or a line that grows from its middle line to its sides.
     */
    private void area(FrostHydraPayload.Zone zone, double part, int color, double alpha) {
        if (part <= 0) {
            return;
        }
        if (zone.isLine()) {
            double half = zone.getSize() / 2 * part;
            strip(-half, 0, color, alpha);
            strip(0, half, color, alpha);
        } else {
            double radius = zone.getSize() * part;
            int bands = (int) Math.ceil(radius);
            for (int band = 0; band < bands; band++) {
                double width = radius / bands;
                ring(width * (band + 1), width, color, alpha);
            }
        }
    }

    /**
     * The border of a zone on the floor and a curtain of light over it, so it is seen from afar and behind bumps.
     */
    private void outline(FrostHydraPayload.Zone zone, int color, double alpha, double height) {
        if (!zone.isLine()) {
            ring(zone.getSize(), BORDER, color, alpha);
            if (height > 0) {
                wall(zone.getSize(), color, alpha * 0.55, height);
            }
            return;
        }
        double half = zone.getSize() / 2;
        strip(-half, -half + BORDER, color, alpha);
        strip(half - BORDER, half, color, alpha);
        if (height > 0) {
            for (int side = -1; side <= 1; side += 2) {
                sideWall(side * half, color, alpha * 0.55, height);
            }
        }
    }

    private static int segments(double radius) {
        return (int) Math.max(MIN_SEGMENTS, Math.min(MAX_SEGMENTS, radius * SEGMENTS_PER_BLOCK));
    }

    /**
     * A flat ring around the middle of the zone, {@code width} inward from its outer radius.
     */
    private void ring(double outer, double width, int color, double alpha) {
        if (outer <= 0) {
            return;
        }
        double inner = Math.max(0, outer - width);
        int segments = segments(outer);
        for (int i = 0; i < segments; i++) {
            double from = 2 * Math.PI * i / segments;
            double to = 2 * Math.PI * (i + 1) / segments;
            floorVertex(place.x + Math.cos(from) * inner, place.z + Math.sin(from) * inner, color, alpha);
            floorVertex(place.x + Math.cos(from) * outer, place.z + Math.sin(from) * outer, color, alpha);
            floorVertex(place.x + Math.cos(to) * outer, place.z + Math.sin(to) * outer, color, alpha);
            floorVertex(place.x + Math.cos(to) * inner, place.z + Math.sin(to) * inner, color, alpha);
        }
    }

    private void wall(double radius, int color, double alpha, double height) {
        int segments = segments(radius);
        for (int i = 0; i < segments; i++) {
            double from = 2 * Math.PI * i / segments;
            double to = 2 * Math.PI * (i + 1) / segments;
            upright(place.x + Math.cos(from) * radius, place.z + Math.sin(from) * radius,
                    place.x + Math.cos(to) * radius, place.z + Math.sin(to) * radius, color, alpha, height);
        }
    }

    /**
     * A part of a line along its whole length, between two distances to the side of its middle line.
     */
    private void strip(double fromSide, double toSide, int color, double alpha) {
        double dx = place.toX - place.x;
        double dz = place.toZ - place.z;
        double length = Math.hypot(dx, dz);
        if (length == 0) {
            return;
        }
        double sideX = -dz / length;
        double sideZ = dx / length;
        int pieces = (int) Math.ceil(length);
        for (int i = 0; i < pieces; i++) {
            double x = place.x + dx * i / pieces;
            double z = place.z + dz * i / pieces;
            double nextX = place.x + dx * (i + 1) / pieces;
            double nextZ = place.z + dz * (i + 1) / pieces;
            floorVertex(x + sideX * fromSide, z + sideZ * fromSide, color, alpha);
            floorVertex(x + sideX * toSide, z + sideZ * toSide, color, alpha);
            floorVertex(nextX + sideX * toSide, nextZ + sideZ * toSide, color, alpha);
            floorVertex(nextX + sideX * fromSide, nextZ + sideZ * fromSide, color, alpha);
        }
    }

    private void sideWall(double side, int color, double alpha, double height) {
        double dx = place.toX - place.x;
        double dz = place.toZ - place.z;
        double length = Math.hypot(dx, dz);
        if (length == 0) {
            return;
        }
        double offsetX = -dz / length * side;
        double offsetZ = dx / length * side;
        int pieces = (int) Math.ceil(length);
        for (int i = 0; i < pieces; i++) {
            upright(place.x + dx * i / pieces + offsetX, place.z + dz * i / pieces + offsetZ,
                    place.x + dx * (i + 1) / pieces + offsetX, place.z + dz * (i + 1) / pieces + offsetZ,
                    color, alpha, height);
        }
    }

    /**
     * A piece of a curtain: full at the floor, gone at its top.
     */
    private void upright(double x, double z, double nextX, double nextZ, int color, double alpha, double height) {
        double y = floor(x, z) + LIFT;
        double nextY = floor(nextX, nextZ) + LIFT;
        vertex(x, y, z, color, alpha);
        vertex(nextX, nextY, nextZ, color, alpha);
        vertex(nextX, nextY + height, nextZ, color, 0);
        vertex(x, y + height, z, color, 0);
    }

    private void floorVertex(double x, double z, int color, double alpha) {
        vertex(x, floor(x, z) + LIFT, z, color, alpha);
    }

    private void vertex(double x, double y, double z, int color, double alpha) {
        buffer.pos(x - cameraX, y - cameraY, z - cameraZ)
                .color(color >> 16 & 0xFF, color >> 8 & 0xFF, color & 0xFF, (int) (alpha * 255))
                .endVertex();
    }

}
