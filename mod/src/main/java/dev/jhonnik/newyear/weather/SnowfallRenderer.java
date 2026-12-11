package dev.jhonnik.newyear.weather;

import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.Bean;
import dev.xdark.clientapi.block.Block;
import dev.xdark.clientapi.block.Blocks;
import dev.xdark.clientapi.block.material.Material;
import dev.xdark.clientapi.block.state.BlockState;
import dev.xdark.clientapi.entity.Entity;
import dev.xdark.clientapi.event.render.RenderPass;
import dev.xdark.clientapi.opengl.GlStateManager;
import dev.xdark.clientapi.render.BufferBuilder;
import dev.xdark.clientapi.render.DefaultVertexFormats;
import dev.xdark.clientapi.render.Tessellator;
import dev.xdark.clientapi.world.World;
import dev.xdark.clientapi.world.chunk.Chunk;
import gg.cristalix.enginex.Enginex;
import org.lwjgl.opengl.GL11;

import java.util.Arrays;
import java.util.BitSet;
import java.util.Random;

/**
 * The falling snow around the camera. The server only says whether it falls and how; the flakes live and move here.
 * <p>
 * The flakes fill a box around the camera and wrap around its sides as the camera moves, so a flight never runs out
 * of snow. A flake falls until it reaches the first solid block below it and starts again at the top. The surface of
 * each column is looked up a few columns a frame and kept in a grid around the camera, so the world is never scanned
 * at once. Blocks from the config, such as the barriers above a map, do not stop the snow.
 */
public final class SnowfallRenderer implements Bean {

    /** Columns whose surface is looked up each frame. */
    private static final int COLUMN_BUDGET = 64;
    /** How often a known column is looked up again, for blocks that were placed or broken. */
    private static final long COLUMN_REFRESH_MILLIS = 4000;
    /** How long to wait before looking again at a column whose chunk has not loaded yet. */
    private static final long COLUMN_RETRY_MILLIS = 500;
    /** Not looked up yet. */
    private static final int UNKNOWN = Integer.MIN_VALUE;
    /** Nothing below stops the snow. */
    private static final int OPEN = Integer.MIN_VALUE + 1;

    /** How long the snow takes to come in or go away, in seconds. */
    private static final double FADE_SECONDS = 1.5;
    /** The longest step of the simulation, so a frozen frame does not throw every flake to the ground. */
    private static final double MAX_STEP_SECONDS = 0.1;
    /** The share of the radius over which the flakes fade out to the edge of the snow. */
    private static final double EDGE_FADE_SHARE = 0.35;
    /** The blocks over which the flakes fade in at the top and out at the bottom of the snow. */
    private static final double HEIGHT_FADE = 2;
    /** Flakes closer to the camera fade out, so none fills the screen. */
    private static final double NEAR_FADE = 1.5;

    private final Random random = new Random();
    private final BitSet ignoredBlocks = new BitSet();

    private SnowfallPayload.Settings settings;
    private boolean enabled;
    private double intensity;
    private double time;
    private long lastFrameNanos;
    private boolean respawnAll;
    private World world;

    private int flakes;
    private double[] flakeX = new double[0];
    private double[] flakeY = new double[0];
    private double[] flakeZ = new double[0];
    private float[] flakeSize = new float[0];
    private float[] flakeSpeed = new float[0];
    private float[] flakePhase = new float[0];

    private int gridSize;
    private int[] columnX = new int[0];
    private int[] columnZ = new int[0];
    private int[] columnSurface = new int[0];
    private long[] columnCheckedAt = new long[0];
    private boolean[] columnQueued = new boolean[0];
    private int[] queue = new int[0];
    private int queueHead;
    private int queueSize;

    @Override
    public void init() {
        MessageService.registerListener(SnowfallPayload.class, SnowfallPayload.CHANNEL, this::update);
        Enginex.registerEvent(RenderPass.class, event -> render());
    }

    private void update(SnowfallPayload payload) {
        if (payload == null) {
            return;
        }
        SnowfallPayload.Settings next = payload.getSettings();
        enabled = payload.isEnabled() && next != null && next.getFlakes() > 0;
        if (enabled && !next.equals(settings)) {
            apply(next);
        }
    }

    private void apply(SnowfallPayload.Settings next) {
        settings = next;
        ignoredBlocks.clear();
        for (String name : next.getIgnoredBlocks()) {
            Block block = Block.of(name);
            if (block != null) {
                ignoredBlocks.set(block.getId());
            }
        }

        flakes = next.getFlakes();
        flakeX = new double[flakes];
        flakeY = new double[flakes];
        flakeZ = new double[flakes];
        flakeSize = new float[flakes];
        flakeSpeed = new float[flakes];
        flakePhase = new float[flakes];
        respawnAll = true;

        gridSize = (int) Math.ceil(next.getRadius()) * 2 + 2;
        int cells = gridSize * gridSize;
        columnX = new int[cells];
        columnZ = new int[cells];
        columnSurface = new int[cells];
        columnCheckedAt = new long[cells];
        columnQueued = new boolean[cells];
        queue = new int[cells];
        clearColumns();
    }

    private void clearColumns() {
        Arrays.fill(columnX, Integer.MIN_VALUE);
        Arrays.fill(columnZ, Integer.MIN_VALUE);
        Arrays.fill(columnSurface, UNKNOWN);
        Arrays.fill(columnCheckedAt, 0);
        Arrays.fill(columnQueued, false);
        queueHead = 0;
        queueSize = 0;
    }

    private void render() {
        long now = System.nanoTime();
        double step = lastFrameNanos == 0 ? 0 : Math.min((now - lastFrameNanos) / 1e9, MAX_STEP_SECONDS);
        lastFrameNanos = now;

        double target = enabled ? 1 : 0;
        if (intensity != target) {
            double change = step / FADE_SECONDS;
            intensity = enabled ? Math.min(1, intensity + change) : Math.max(0, intensity - change);
        }
        if (intensity <= 0 || settings == null) {
            return;
        }

        World currentWorld = Enginex.getWorld();
        Entity camera = Enginex.getMinecraft().getRenderViewEntity();
        if (currentWorld == null || camera == null) {
            return;
        }
        if (currentWorld != world) {
            world = currentWorld;
            clearColumns();
            respawnAll = true;
        }

        float partialTicks = Enginex.getRenderPartialTicks();
        double originX = camera.getLastX() + (camera.getX() - camera.getLastX()) * partialTicks;
        double originY = camera.getLastY() + (camera.getY() - camera.getLastY()) * partialTicks;
        double originZ = camera.getLastZ() + (camera.getZ() - camera.getLastZ()) * partialTicks;
        double centerY = originY + camera.getEyeHeight();

        long millis = System.currentTimeMillis();
        if (respawnAll) {
            respawnAll = false;
            for (int i = 0; i < flakes; i++) {
                spawn(i, originX, originZ, centerY - settings.getHeight() / 2 + random.nextDouble() * settings.getHeight());
            }
        }
        time += step;
        move(step, originX, centerY, originZ, millis);
        lookUpColumns(millis);
        float yaw = camera.getPrevRotationYaw() + (camera.getRotationYaw() - camera.getPrevRotationYaw()) * partialTicks;
        float pitch = camera.getPrevRotationPitch() + (camera.getRotationPitch() - camera.getPrevRotationPitch()) * partialTicks;
        draw(originX, originY, originZ, centerY, yaw, pitch, millis);
    }

    private void spawn(int i, double centerX, double centerZ, double y) {
        double radius = settings.getRadius();
        double share = random.nextDouble();
        flakeX[i] = centerX + (random.nextDouble() * 2 - 1) * radius;
        flakeZ[i] = centerZ + (random.nextDouble() * 2 - 1) * radius;
        flakeY[i] = y;
        flakeSize[i] = (float) lerp(settings.getMinSize(), settings.getMaxSize(), share);
        // Bigger flakes fall a little faster, with some spread so the snow does not fall in layers.
        flakeSpeed[i] = (float) lerp(settings.getMinFallSpeed(), settings.getMaxFallSpeed(), share * 0.6 + random.nextDouble() * 0.4);
        flakePhase[i] = (float) (random.nextDouble() * Math.PI * 2);
    }

    private void move(double step, double centerX, double centerY, double centerZ, long millis) {
        double radius = settings.getRadius();
        double span = radius * 2;
        double halfHeight = settings.getHeight() / 2;
        double top = centerY + halfHeight;
        double bottom = centerY - halfHeight;
        double windX = settings.getWindX() * step;
        double windZ = settings.getWindZ() * step;

        for (int i = 0; i < flakes; i++) {
            double x = flakeX[i] + windX;
            double z = flakeZ[i] + windZ;
            double y = flakeY[i] - flakeSpeed[i] * step;

            // The box follows the camera: a flake left behind comes back on the other side.
            if (x - centerX > radius) {
                x -= span;
            } else if (centerX - x > radius) {
                x += span;
            }
            if (z - centerZ > radius) {
                z -= span;
            } else if (centerZ - z > radius) {
                z += span;
            }
            if (y > top) {
                y -= settings.getHeight();
            }
            flakeX[i] = x;
            flakeZ[i] = z;
            flakeY[i] = y;

            int surface = surface(floor(x), floor(z), millis);
            if (y < bottom || surface != UNKNOWN && y < surface) {
                spawn(i, centerX, centerZ, top - random.nextDouble());
            }
        }
    }

    /**
     * The height the snow falls to in a column, or {@link #UNKNOWN} until it has been looked up. A column not known
     * yet, or known too long ago, is put in the queue.
     */
    private int surface(int x, int z, long millis) {
        int cell = Math.floorMod(x, gridSize) * gridSize + Math.floorMod(z, gridSize);
        if (columnX[cell] != x || columnZ[cell] != z) {
            columnX[cell] = x;
            columnZ[cell] = z;
            columnSurface[cell] = UNKNOWN;
            columnCheckedAt[cell] = 0;
        }
        int surface = columnSurface[cell];
        long age = millis - columnCheckedAt[cell];
        if (!columnQueued[cell] && age > (surface == UNKNOWN ? COLUMN_RETRY_MILLIS : COLUMN_REFRESH_MILLIS)) {
            columnQueued[cell] = true;
            queue[(queueHead + queueSize) % queue.length] = cell;
            queueSize++;
        }
        return surface;
    }

    private void lookUpColumns(long millis) {
        for (int done = 0; done < COLUMN_BUDGET && queueSize > 0; done++) {
            int cell = queue[queueHead];
            queueHead = (queueHead + 1) % queue.length;
            queueSize--;
            columnQueued[cell] = false;
            columnCheckedAt[cell] = millis;
            int surface = findSurface(columnX[cell], columnZ[cell]);
            if (surface != UNKNOWN) {
                columnSurface[cell] = surface;
            }
        }
    }

    /** The top of the highest block in a column that stops the snow, as rain in the game would stop. */
    private int findSurface(int x, int z) {
        Chunk chunk = world.getChunk(x >> 4, z >> 4);
        if (chunk == null || chunk.isEmpty()) {
            return UNKNOWN;
        }
        int air = Blocks.AIR.getId();
        for (int y = chunk.getTopFilledSegment() + 15; y >= 0; y--) {
            BlockState state = chunk.getBlockState(x & 15, y, z & 15);
            Block block = state.getBlock();
            int id = block.getId();
            if (id == air || ignoredBlocks.get(id)) {
                continue;
            }
            Material material = block.getMaterial(state);
            if (material.blocksMovement() || material.isLiquid()) {
                return y + 1;
            }
        }
        return OPEN;
    }

    private void draw(double originX, double originY, double originZ, double centerY, float yaw, float pitch, long millis) {
        // The axes of the screen in the world, so every flake faces the camera: right lies flat along the yaw, up
        // leans with the pitch. A view from behind or from the front looks along the same line, so one plane serves
        // every view.
        double yawRadians = Math.toRadians(yaw);
        double pitchRadians = Math.toRadians(pitch);
        double yawSin = Math.sin(yawRadians);
        double yawCos = Math.cos(yawRadians);
        double pitchSin = Math.sin(pitchRadians);
        double upX = -yawSin * pitchSin;
        double upY = Math.cos(pitchRadians);
        double upZ = yawCos * pitchSin;

        double radius = settings.getRadius();
        double edge = radius * EDGE_FADE_SHARE;
        double halfHeight = settings.getHeight() / 2;
        double top = centerY + halfHeight;
        double bottom = centerY - halfHeight;
        double alpha = settings.getAlpha() * intensity * 255;
        double swayAngle = time * settings.getSwayFrequency() * Math.PI * 2;
        double sway = settings.getSwayAmplitude();

        Tessellator tessellator = Enginex.getTessellator();
        BufferBuilder buffer = tessellator.getBufferBuilder();
        buffer.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);

        for (int i = 0; i < flakes; i++) {
            double y = flakeY[i];
            int surface = surface(floor(flakeX[i]), floor(flakeZ[i]), millis);
            if (surface == UNKNOWN || y < surface) {
                continue;
            }
            double phase = flakePhase[i];
            double x = flakeX[i] + Math.sin(swayAngle + phase) * sway - originX;
            double z = flakeZ[i] + Math.cos(swayAngle * 0.8 + phase) * sway * 0.6 - originZ;
            double horizontal = Math.sqrt(x * x + z * z);
            if (horizontal >= radius) {
                continue;
            }
            double relativeY = y - originY;
            double distance = Math.sqrt(horizontal * horizontal + (y - centerY) * (y - centerY));
            double fade = clamp((radius - horizontal) / edge)
                    * clamp((top - y) / HEIGHT_FADE)
                    * clamp((y - bottom) / HEIGHT_FADE)
                    * clamp(distance / NEAR_FADE);
            int a = (int) (alpha * fade);
            if (a < 2) {
                continue;
            }

            double half = flakeSize[i] / 2;
            double rx = yawCos * half;
            double rz = yawSin * half;
            double ux = upX * half;
            double uy = upY * half;
            double uz = upZ * half;
            buffer.pos(x - rx - ux, relativeY - uy, z - rz - uz).color(255, 255, 255, a).endVertex();
            buffer.pos(x - rx + ux, relativeY + uy, z - rz + uz).color(255, 255, 255, a).endVertex();
            buffer.pos(x + rx + ux, relativeY + uy, z + rz + uz).color(255, 255, 255, a).endVertex();
            buffer.pos(x + rx - ux, relativeY - uy, z + rz - uz).color(255, 255, 255, a).endVertex();
        }

        GlStateManager.disableTexture2D();
        GlStateManager.disableLighting();
        GlStateManager.disableCull();
        GlStateManager.disableAlpha();
        GlStateManager.enableBlend();
        GlStateManager.blendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GlStateManager.depthMask(false);
        Enginex.getClientApi().minecraft().getEntityRenderer().disableLightmap();

        tessellator.draw();

        Enginex.getClientApi().minecraft().getEntityRenderer().enableLightmap();
        GlStateManager.depthMask(true);
        GlStateManager.disableBlend();
        GlStateManager.enableAlpha();
        GlStateManager.enableCull();
        GlStateManager.enableTexture2D();
    }

    private static int floor(double value) {
        int truncated = (int) value;
        return value < truncated ? truncated - 1 : truncated;
    }

    private static double lerp(double from, double to, double share) {
        return from + (to - from) * share;
    }

    private static double clamp(double value) {
        return value < 0 ? 0 : value > 1 ? 1 : value;
    }
}
