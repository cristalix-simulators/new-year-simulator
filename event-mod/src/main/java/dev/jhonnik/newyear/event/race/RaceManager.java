package dev.jhonnik.newyear.event.race;

import gg.cristalix.enginex.sound.SoundPlayer;
import dev.jhonnik.newyear.NewYearSound;
import dev.jhonnik.newyear.event.common.Ability;
import dev.jhonnik.newyear.event.common.ArenaElements;
import dev.jhonnik.newyear.event.common.ArenaHudManager;
import dev.jhonnik.newyear.gift.sleigh.SleighFlightCamera;
import dev.jhonnik.newyear.i18n.NewYearI18n;
import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.Bean;
import dev.matswuuu.simulator.element.WorldCompoundDisplay;
import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.xdark.clientapi.entity.EntityPlayerSP;
import dev.xdark.clientapi.entity.FakeEntityArmorStand;
import dev.xdark.clientapi.entity.FakeEntityPlayer;
import dev.xdark.clientapi.event.input.KeyPress;
import dev.xdark.clientapi.event.input.MousePress;
import dev.xdark.clientapi.event.lifecycle.GameTickPre;
import dev.xdark.clientapi.event.render.EntitiesRenderPost;
import dev.xdark.clientapi.event.render.EntitiesRenderPre;
import dev.xdark.clientapi.event.render.FogCompute;
import dev.xdark.clientapi.event.render.OrientCamera;
import dev.xdark.clientapi.math.AxisAlignedBB;
import dev.xdark.clientapi.world.World;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.color.palette.Palette;
import gg.cristalix.enginex.element.model.type.WorldBedrockModel;
import gg.cristalix.enginex.math.V3;
import gg.cristalix.enginex.render.context.type.WorldContext;
import gg.cristalix.enginex.settings.GameSettings;
import org.lwjgl.input.Keyboard;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * The sleigh race on the client. The sleigh of the player is flown here with the keys, so it is smooth, and the camera is
 * the one of the gift delivery. Everything that is seen is drawn here with models and no entities, so it is seen from
 * anywhere in the arena: the own sleigh and the rider (the way the delivery does it), the rings, and the sleighs of the
 * others with their names, moved smoothly between the positions that the server sends a few times a second. The server
 * takes the reported position, carries the real player to it (so the chunks around the camera are the right ones) and
 * decides which rings were passed.
 */
public final class RaceManager implements Bean {

    private static final double MAX_FRAME_SECONDS = 0.1;
    /**
     * The body of the sleigh for the blocks, around the feet of the rider: it reaches a little below them and over the
     * head.
     */
    private static final double BODY_HALF_WIDTH = 0.8;
    private static final double BODY_BOTTOM = -0.3;
    private static final double BODY_TOP = 1.7;
    private static final int REPORT_EVERY_TICKS = 4;
    /**
     * The whole arena should be in sight.
     */
    private static final int MODEL_DISTANCE = 1024;
    /**
     * The name is the name tag of a small invisible armor stand over the sleigh, so it is drawn by the game the way the
     * name of a player is: facing the camera, the same size, the same distance. This is how high the stand is.
     */
    private static final double NAME_OFFSET = 0.8;
    private static final double FOLLOW_RATE = 12;
    /**
     * The others are drawn where they are by now: the last position plus the way they went since it was taken, with a
     * lead for the time the message took. A message that does not come is not waited for longer than this.
     */
    private static final double PREDICT_LEAD_SECONDS = 0.1;
    private static final double PREDICT_MAX_SECONDS = 0.5;
    private static final Set<Integer> BLOCKED_KEYS = Collections.unmodifiableSet(new HashSet<>(Arrays.asList(
            Keyboard.KEY_SPACE, Keyboard.KEY_W, Keyboard.KEY_A, Keyboard.KEY_S, Keyboard.KEY_D, Keyboard.KEY_LSHIFT,
            Keyboard.KEY_LCONTROL)));

    private static boolean racing;

    private final ArenaHudManager arenaHud;
    private final SleighFlightCamera camera = new SleighFlightCamera();

    private RacePayload.Start start;
    private RaceFlight flight;
    private boolean active;
    private String phase = RacePayload.PHASE_PREPARED;
    private int nextRing;
    private boolean showPlayers = true;
    private float[] lastPositions = new float[0];

    private final List<WorldBedrockModel> ringModels = new ArrayList<>();
    private WorldBedrockModel nextModel;
    private WorldBedrockModel goldModel;
    private boolean nextGold;
    private boolean shownGold;
    private int shownNext = -1;
    private final Map<Integer, Other> others = new HashMap<>();
    private long positionsAt;

    /**
     * The sleigh of another player and the name over it. It follows the position that the server sent.
     */
    private static final class Other {

        private final WorldBedrockModel model;
        private final FakeEntityArmorStand name;
        private boolean nameShown;
        private double x;
        private double y;
        private double z;
        private double yaw;
        private double targetX;
        private double targetY;
        private double targetZ;
        private double targetYaw;
        private double targetPitch;
        private double speed;
        private boolean placed;
        private boolean present;

        private Other(WorldBedrockModel model, FakeEntityArmorStand name) {
            this.model = model;
            this.name = name;
        }
    }

    private World visualsWorld;
    private EntityPlayerSP hiddenPlayer;
    private FakeEntityPlayer rider;
    private WorldBedrockModel model;
    private boolean wasInvisible;
    private long lastFrame;
    private int reportTicks;
    private final List<AxisAlignedBB> collisionBoxes = new ArrayList<>();

    public RaceManager(ArenaHudManager arenaHud) {
        this.arenaHud = arenaHud;
    }

    @Override
    public void init() {
        MessageService.registerListener(RacePayload.Start.class, RacePayload.START,
                payload -> Enginex.getMinecraft().execute(() -> onStart(payload)));
        MessageService.registerListener(RacePayload.State.class, RacePayload.STATE,
                payload -> Enginex.getMinecraft().execute(() -> onState(payload)));
        MessageService.registerListener(RacePayload.Positions.class, RacePayload.POSITIONS,
                payload -> Enginex.getMinecraft().execute(() -> onPositions(payload)));
        MessageService.registerListener(RacePayload.State.class, RacePayload.END,
                payload -> Enginex.getMinecraft().execute(this::clear));

        Enginex.registerEvent(OrientCamera.class, this::onCamera);
        // The fog of the game would fade the rings far away into the sky, the arena is open and needs none.
        Enginex.registerEvent(FogCompute.class, event -> {
            if (active) {
                event.setEnabled(false);
            }
        });
        Enginex.registerEvent(EntitiesRenderPre.class, event -> {
            if (active && hiddenPlayer != null) {
                updateRider();
                camera.beforeEntities();
            }
        });
        Enginex.registerEvent(EntitiesRenderPost.class, event -> camera.afterEntities());
        Enginex.registerEvent(GameTickPre.class, event -> tick());
        Enginex.registerEvent(MousePress.class, event -> {
            if (active && Enginex.getScreen() == null) {
                event.setCancelled(true);
            }
        });
        Enginex.registerEvent(KeyPress.class, event -> {
            if (!active || Enginex.getScreen() != null) {
                return;
            }
            if (BLOCKED_KEYS.contains(event.getKey())) {
                event.setCancelled(true);
            }
        });
    }

    /**
     * Shows or hides the sleighs of the other racers, with the key shown in the controls.
     */
    public void togglePlayers() {
        showPlayers = !showPlayers;
    }

    private void onStart(RacePayload.Start payload) {
        clear();
        if (payload == null || payload.getFlight() == null || payload.getSpawn() == null) {
            return;
        }

        start = payload;
        flight = new RaceFlight(payload.getFlight(), payload.getSpawn(), (float) payload.getSpawnYaw(), this::blocked);
        phase = RacePayload.PHASE_PREPARED;
        nextRing = 1;
        lastFrame = 0;
        reportTicks = 0;
        showPlayers = !payload.isHidePlayers();
        lastPositions = new float[0];
        active = true;
        racing = true;

        createVisuals();
    }

    private void onState(RacePayload.State payload) {
        if (!active || payload == null) {
            return;
        }

        phase = payload.getPhase() == null ? phase : payload.getPhase();
        nextRing = payload.getNextRing();
        nextGold = payload.isNextGold();
        updateNext();
    }

    private void onPositions(RacePayload.Positions payload) {
        if (!active || payload == null || payload.getData() == null) {
            return;
        }

        lastPositions = payload.getData();
        positionsAt = System.nanoTime();
        applyPositions();
    }

    /**
     * Takes the positions that the server sent. Whoever is not in them is not in the race any more. The last ones are
     * kept, so a world that is set up again gets its sleighs back before the next message.
     */
    private void applyPositions() {
        if (start == null || visualsWorld == null) {
            return;
        }

        for (Other other : others.values()) {
            other.present = false;
        }
        float[] data = lastPositions;
        for (int i = 0; i + RacePayload.POSITION_STRIDE <= data.length; i += RacePayload.POSITION_STRIDE) {
            int index = (int) data[i];
            if (index < 0 || index >= start.getRacers().size()
                    || start.getRacers().get(index).getId().equals(start.getPlayerId())) {
                continue;
            }

            Other other = others.get(index);
            if (other == null) {
                other = createOther(start.getRacers().get(index).getName());
                others.put(index, other);
            }
            other.present = true;
            other.targetX = data[i + 1];
            other.targetY = data[i + 2];
            other.targetZ = data[i + 3];
            other.targetYaw = data[i + 4];
            other.targetPitch = data[i + 5];
            other.speed = data[i + 6];
        }
    }

    private Other createOther(String name) {
        WorldBedrockModel sleigh = null;
        if (start.getSleighModel() != null) {
            sleigh = createWorldModel(start.getSleighModel());
        }
        FakeEntityArmorStand tag = Enginex.getClientApi().entityProvider().newFakeArmorStand(Enginex.getWorld());
        tag.setEntityId((int) (-Math.random() * 100_000));
        tag.setUniqueId(UUID.randomUUID());
        tag.setNoGravity(true);
        tag.setInvisible(true);
        tag.setSmall(true);
        tag.setSize(0.3F, 0.3F);
        tag.setCustomNameTag(name == null ? "" : name);
        tag.setAlwaysRenderNameTag(true);
        return new Other(sleigh, tag);
    }

    private static WorldBedrockModel createWorldModel(dev.matswuuu.simulator.visual.display.model.ModelDisplay display) {
        WorldBedrockModel model = WorldCompoundDisplay.createModel(display);
        model.setInteractive(false);
        model.setEnableFrustumCulling(false);
        model.setWorldRenderDistance(MODEL_DISTANCE);
        WorldContext.get().addChild(model);
        return model;
    }

    /**
     * The ring to fly through next takes the place of the ordinary one.
     */
    private void updateNext() {
        if (nextModel == null || ringModels.isEmpty() || start == null) {
            return;
        }

        int index = nextRing - 1;
        boolean gold = nextGold && goldModel != null;
        if (index == shownNext && gold == shownGold) {
            return;
        }
        if (shownNext >= 0 && shownNext < ringModels.size()) {
            ringModels.get(shownNext).setEnabled(true);
        }
        if (index >= 0 && index < ringModels.size()) {
            RacePayload.Ring ring = start.getRings().get(index);
            ringModels.get(index).setEnabled(false);
            WorldBedrockModel shown = gold ? goldModel : nextModel;
            shown.setPos(new V3(ring.getPos()[0], ring.getPos()[1], ring.getPos()[2]));
            shown.setRotation(new V3(0, ring.getYaw(), 0));
            shown.setEnabled(true);
            WorldBedrockModel hidden = gold ? nextModel : goldModel;
            if (hidden != null) {
                hidden.setEnabled(false);
            }
        } else {
            nextModel.setEnabled(false);
            if (goldModel != null) {
                goldModel.setEnabled(false);
            }
        }
        shownNext = index;
        shownGold = gold;
    }

    /**
     * The key of the boost was pressed.
     */
    public void boost() {
        if (active && Enginex.getScreen() == null && RacePayload.PHASE_RUNNING.equals(phase)) {
            flight.boost();
        }
    }

    private void onCamera(OrientCamera event) {
        if (!active || hiddenPlayer == null || hiddenPlayer != Enginex.getMinecraft().getPlayer()) {
            return;
        }

        frame();
        camera.orient(event, sled(), flight.getYaw(), start.getCameraHeight(), start.getCameraSide(), start.getCameraFocus());
    }

    /**
     * Moves the sleigh once per frame, from the keys that are held.
     */
    @SuppressWarnings("deprecation")
    private void frame() {
        long now = System.nanoTime();
        double seconds = lastFrame == 0 ? 0 : Math.min(MAX_FRAME_SECONDS, (now - lastFrame) / 1_000_000_000.0);
        lastFrame = now;

        if (RacePayload.PHASE_RUNNING.equals(phase)) {
            GameSettings keys = Enginex.getGameSettings();
            flight.step(seconds,
                    axis(keys, Keyboard.KEY_A, Keyboard.KEY_D),
                    axis(keys, Keyboard.KEY_SPACE, Keyboard.KEY_LSHIFT));
        }

        // The real player is what the world is drawn around: its chunks, the pets that follow it and the sky. The
        // server carries it to the sleigh only in steps and a little late, so every frame it is put where the
        // sleigh is, else all of that jumps by a step and shows holes or flickers.
        hiddenPlayer.teleport(flight.getX(), flight.getY(), flight.getZ());
        updateRider();
        updateOthers(seconds);
        hiddenPlayer.setInvisible(true);
    }

    /**
     * The sleighs of the others glide to the positions that the server sent, and the names turn toward the camera.
     */
    private void updateOthers(double seconds) {
        double alpha = Math.min(1, seconds * FOLLOW_RATE);
        double ahead = Math.min(PREDICT_MAX_SECONDS, (System.nanoTime() - positionsAt) / 1_000_000_000.0)
                + PREDICT_LEAD_SECONDS;
        for (Other other : others.values()) {
            double yawRadians = Math.toRadians(other.targetYaw);
            double pitchRadians = Math.toRadians(other.targetPitch);
            double reach = other.speed * ahead;
            double predictedX = other.targetX - Math.sin(yawRadians) * Math.cos(pitchRadians) * reach;
            double predictedY = other.targetY - Math.sin(pitchRadians) * reach;
            double predictedZ = other.targetZ + Math.cos(yawRadians) * Math.cos(pitchRadians) * reach;
            if (!other.placed) {
                other.x = predictedX;
                other.y = predictedY;
                other.z = predictedZ;
                other.yaw = other.targetYaw;
                other.placed = true;
            } else {
                other.x += (predictedX - other.x) * alpha;
                other.y += (predictedY - other.y) * alpha;
                other.z += (predictedZ - other.z) * alpha;
                other.yaw += wrap(other.targetYaw - other.yaw) * alpha;
            }

            boolean visible = showPlayers && other.present;
            if (other.model != null) {
                other.model.setEnabled(visible);
            }
            if (!visible) {
                if (other.nameShown) {
                    other.name.remove();
                    other.nameShown = false;
                }
                continue;
            }

            if (other.model != null) {
                V3 seat = seat(other.yaw);
                other.model.setPos(new V3(other.x - seat.getX(), other.y - seat.getY(), other.z - seat.getZ()));
                other.model.setRotation(new V3(0, other.yaw + start.getModelYaw(), 0));
            }

            other.name.teleport(other.x, other.y + NAME_OFFSET, other.z);
            if (!other.nameShown) {
                other.name.spawn();
                other.nameShown = true;
            }
        }
    }

    private static double wrap(double degrees) {
        double wrapped = degrees % 360;
        if (wrapped > 180) {
            wrapped -= 360;
        } else if (wrapped < -180) {
            wrapped += 360;
        }
        return wrapped;
    }

    /**
     * Whether the body of a sleigh with its rider's feet at the point is inside a block of the world. The chunks around
     * the rider are loaded, the real player is kept near the sleigh.
     */
    private boolean blocked(double x, double y, double z) {
        if (visualsWorld == null || hiddenPlayer == null) {
            return false;
        }

        collisionBoxes.clear();
        visualsWorld.getCollisionBoxes(hiddenPlayer, AxisAlignedBB.of(
                x - BODY_HALF_WIDTH, y + BODY_BOTTOM, z - BODY_HALF_WIDTH,
                x + BODY_HALF_WIDTH, y + BODY_TOP, z + BODY_HALF_WIDTH), false, collisionBoxes);
        return !collisionBoxes.isEmpty();
    }

    private static int axis(GameSettings keys, int positive, int negative) {
        return (keys.isKeyDown(positive) ? 1 : 0) - (keys.isKeyDown(negative) ? 1 : 0);
    }

    /**
     * Where the seat is in relation to the origin of the sleigh model, turned the way the model is turned, like in the
     * delivery. EngineX mirrors world X, so the turn follows V3.rotateY.
     */
    private V3 seat(double yaw) {
        double[] offset = start.getRiderOffset();
        double scale = (start.getSleighModel() == null ? 1 : start.getSleighModel().getScale()) / 16;
        return new V3(offset[0], offset[1], offset[2]).rotateY(yaw + start.getModelYaw()).multiply(scale);
    }

    /**
     * The origin of the sleigh model: the rider sits {@link #seat} away from it, the flight is the position of the rider.
     */
    private V3 sled() {
        V3 seat = seat(flight.getYaw());
        return new V3(flight.getX() - seat.getX(), flight.getY() - seat.getY(), flight.getZ() - seat.getZ());
    }

    /**
     * The sleigh and the rider are put where the flight is, turned the way it flies.
     */
    private void updateRider() {
        if (rider == null || flight == null) {
            return;
        }

        if (model != null) {
            model.setPos(sled());
            model.setRotation(new V3(0, flight.getYaw() + start.getModelYaw(), 0));
        }
        rider.teleport(flight.getX(), flight.getY(), flight.getZ());
        float heading = flight.getYaw();
        rider.setAngle(heading, 0);
        rider.setPrevRotationPitch(0);
        rider.setRenderYawOffset(heading);
        rider.setPrevRenderYawOffset(heading);
        rider.setRotationYawHead(heading);
        rider.setPrevRotationYawHead(heading);
    }

    private void tick() {
        if (!active) {
            return;
        }

        World world = Enginex.getMinecraft().getWorld();
        if (world == null || Enginex.getMinecraft().getPlayer() == null) {
            removeVisuals();
            return;
        }
        if (visualsWorld != world) {
            // The player came to the arena map after the message, or the world was reloaded: set it all up again.
            removeVisuals();
            createVisuals();
        }

        if (RacePayload.PHASE_RUNNING.equals(phase) && ++reportTicks >= REPORT_EVERY_TICKS) {
            reportTicks = 0;
            MessageService.get().sendJson(RacePayload.REPORT, new RacePayload.Report(
                    new double[]{flight.getX(), flight.getY(), flight.getZ()}, flight.getYaw(), flight.isBoosting(),
                    flight.getPitch(), flight.getSpeed()));
        }
        if (RacePayload.PHASE_RUNNING.equals(phase) && flight.isBoosting()) {
            SoundPlayer.play(NewYearSound.RACE_NITRO, 0.35f, 1.0f);
        }
        arenaHud.setAbilities(Collections.singletonList(boostAbility()));
    }

    /**
     * The plate of the boost: full while it can be used, filling up while it cools down.
     */
    private Ability boostAbility() {
        String title = ArenaElements.localize(NewYearI18n.RACE_HUD_BOOST);
        if (flight.isBoosting()) {
            return new Ability(title, ArenaElements.localize(NewYearI18n.RACE_HUD_BOOSTING), 1,
                    AbstractMenu.ACCENT_HOVER);
        }
        double left = flight.getCooldownLeft();
        if (left <= 0) {
            return new Ability(title, ArenaElements.localize(NewYearI18n.ARENA_ABILITY_READY), 1,
                    AbstractMenu.ACCENT_HOVER);
        }
        return new Ability(title,
                ArenaElements.localize(SimulatorI18n.of(NewYearI18n.ARENA_SECONDS, ArenaElements.tenths(left))),
                1 - left / start.getFlight().getBoostCooldown(), Palette.BLUE_LIGHT);
    }

    private void createVisuals() {
        World world = Enginex.getMinecraft().getWorld();
        EntityPlayerSP player = Enginex.getMinecraft().getPlayer();
        if (world == null || player == null || start == null) {
            return;
        }

        visualsWorld = world;
        hiddenPlayer = player;
        wasInvisible = player.isInvisible();
        rider = Enginex.getClientApi().entityProvider().newFakePlayer(player);
        rider.setNoGravity(true);
        rider.setInvisible(false);
        rider.enableRidingAnimation();
        if (start.getSleighModel() != null) {
            model = createWorldModel(start.getSleighModel());
        }
        createRings();
        updateRider();
        rider.spawn();
        applyPositions();
    }

    private void createRings() {
        if (start.getRingModel() == null) {
            return;
        }

        for (RacePayload.Ring ring : start.getRings()) {
            WorldBedrockModel ringModel = createWorldModel(start.getRingModel());
            ringModel.setPos(new V3(ring.getPos()[0], ring.getPos()[1], ring.getPos()[2]));
            ringModel.setRotation(new V3(0, ring.getYaw(), 0));
            ringModels.add(ringModel);
        }
        if (start.getNextRingModel() != null) {
            nextModel = createWorldModel(start.getNextRingModel());
            nextModel.setEnabled(false);
        }
        if (start.getGoldRingModel() != null) {
            goldModel = createWorldModel(start.getGoldRingModel());
            goldModel.setEnabled(false);
        }
        shownNext = -1;
        updateNext();
    }

    private static void removeModel(WorldBedrockModel model) {
        if (model == null) {
            return;
        }
        WorldContext.get().removeChild(model);
        if (model.getModel() != null) {
            model.getModel().resetContext(model.getRenderId());
        }
    }

    private void removeVisuals() {
        camera.clear();
        if (rider != null) {
            rider.remove();
            rider = null;
        }
        removeModel(model);
        model = null;
        ringModels.forEach(RaceManager::removeModel);
        ringModels.clear();
        removeModel(nextModel);
        nextModel = null;
        removeModel(goldModel);
        goldModel = null;
        nextGold = false;
        shownGold = false;
        shownNext = -1;
        for (Other other : others.values()) {
            removeModel(other.model);
            if (other.nameShown) {
                other.name.remove();
            }
        }
        others.clear();
        if (hiddenPlayer != null) {
            hiddenPlayer.setInvisible(wasInvisible);
            hiddenPlayer = null;
        }
        visualsWorld = null;
    }

    /**
     * The race is over or the mod is closing: the rider and the camera go, the HUD goes away.
     */
    private void clear() {
        removeVisuals();
        active = false;
        racing = false;
        start = null;
        flight = null;
        arenaHud.setAbilities(Collections.emptyList());
    }

    @Override
    public void destroy() {
        clear();
    }

}
