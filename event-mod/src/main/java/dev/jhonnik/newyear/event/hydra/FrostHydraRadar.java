package dev.jhonnik.newyear.event.hydra;

import com.mojang.authlib.GameProfile;
import dev.jhonnik.newyear.event.common.ArenaElements;
import dev.jhonnik.newyear.event.common.ArenaPlate;
import dev.jhonnik.newyear.event.common.HudAnchor;
import dev.jhonnik.newyear.event.common.MapCanvas;
import dev.jhonnik.newyear.i18n.NewYearI18n;
import dev.matswuuu.simulator.SimulatorTexture;
import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.xdark.clientapi.entity.EntityPlayerSP;
import dev.xdark.clientapi.network.NetworkPlayerInfo;
import dev.xdark.clientapi.opengl.GlStateManager;
import dev.xdark.clientapi.resource.ResourceLocation;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.color.Color;
import gg.cristalix.enginex.color.palette.Palette;
import gg.cristalix.enginex.element.Container;
import gg.cristalix.enginex.element.carved.CarvedRectangle;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.DoubleSupplier;

/**
 * The map of the hydra fight in the top left corner: the whole arena with the hydra in the middle, turned with the
 * player, so up on the map is straight ahead. The hydra and the players are their heads: an arrow shows where the hydra
 * looks, the own head has a gold frame and an arrow, a frozen team mate a blue frame and a ring that calls for help.
 * The rest are the zones of the attacks, the lanterns, the gifts and the helpers of the hydra. Under the map is the
 * legend of the marks that are on it now, with their number; only the frozen team mates stand out in it.
 */
final class FrostHydraRadar {

    private static final double SIZE = 220;
    private static final double EDGE = 10;
    private static final double LEGEND_ROW = 18;
    private static final double SWATCH = 10;
    private static final double LEGEND_TEXT_X = SWATCH + 8;

    private static final int FLOOR_COLOR = Palette.WHITE.getDecimal(0.13);
    private static final int WALL_COLOR = Palette.CYAN_LIGHT.getDecimal(0.6);
    private static final int HYDRA_COLOR = Palette.PURPLE_LIGHT.getDecimal(1);
    private static final int LANTERN_GLOW_COLOR = Palette.ORANGE_LIGHT.getDecimal(0.33);
    private static final int LANTERN_COLOR = Palette.ORANGE_LIGHT.getDecimal(1);
    private static final int LANTERN_OUT_COLOR = Palette.GRAY_MIDDLE.getDecimal(1);
    private static final int GIFT_COLOR = Palette.YELLOW_LIGHT.getDecimal(1);
    private static final int ELF_COLOR = Palette.RED_LIGHT.getDecimal(1);
    private static final int SNOWMAN_COLOR = Palette.WHITE.getDecimal(1);
    private static final int FROZEN_COLOR = Palette.CYAN_LIGHT.getDecimal(1);
    private static final int OWN_COLOR = Palette.YELLOW.getDecimal(1);

    private static final ResourceLocation HYDRA_HEAD =
            SimulatorTexture.register(SimulatorTexture.BASE + "hydra/boss_head.png");
    private static final V3 HYDRA_HEAD_SIZE = new V3(32, 24);
    private static final double HYDRA_ARROW_DISTANCE = 22;
    private static final int HEAD = 16;
    private static final int OWN_HEAD = 20;
    private static final double HEAD_EDGE = 2;

    /**
     * A line of the legend: the things of one kind, counted together.
     */
    private static final class Entry {

        private final String key;
        /**
         * The kind of the marks that are counted.
         */
        private final String kind;
        private final Container row;
        private final Text text = new Text()
                .setOriginAndAlign(Relative.LEFT)
                .setPos(new V3(LEGEND_TEXT_X, 0));

        private Entry(String key, String kind, Color color, Color textColor) {
            this.key = key;
            this.kind = kind;
            CarvedRectangle swatch = ArenaElements.plate(SWATCH, SWATCH, ArenaElements.SMALL_CARVE, color);
            swatch.setOriginAndAlign(Relative.LEFT);
            text.setColor(textColor);
            this.row = new Container()
                    .setSize(new V3(SIZE, LEGEND_ROW))
                    .addChild(swatch, text);
        }
    }

    /**
     * The head of a player and its place on the map.
     */
    private static final class Head {

        private final GameProfile profile;
        private final int left;
        private final int top;
        private final int size;

        private Head(GameProfile profile, int left, int top, int size) {
            this.profile = profile;
            this.left = left;
            this.top = top;
            this.size = size;
        }
    }

    private final HudAnchor root = new HudAnchor(Relative.TOP_LEFT, ArenaElements.MARGIN, ArenaElements.MARGIN);
    private final Entry[] entries = {
            new Entry(NewYearI18n.FROST_HYDRA_RADAR_LANTERNS, FrostHydraPayload.MARK_LANTERN, Palette.ORANGE_LIGHT,
                    AbstractMenu.TEXT_HOVER),
            new Entry(NewYearI18n.FROST_HYDRA_RADAR_ELVES, FrostHydraPayload.MARK_ELF, Palette.RED_LIGHT,
                    AbstractMenu.TEXT_HOVER),
            new Entry(NewYearI18n.FROST_HYDRA_RADAR_SNOWMEN, FrostHydraPayload.MARK_SNOWMAN, Palette.WHITE,
                    AbstractMenu.TEXT_HOVER),
            new Entry(NewYearI18n.FROST_HYDRA_RADAR_FROZEN, FrostHydraPayload.MARK_ALLY_FROZEN, Palette.CYAN_LIGHT,
                    Palette.CYAN_LIGHT),
            new Entry(NewYearI18n.FROST_HYDRA_RADAR_GIFTS, FrostHydraPayload.MARK_GIFT, Palette.YELLOW_LIGHT,
                    AbstractMenu.TEXT_HOVER)
    };

    private final FrostHydraZones zones;
    private final DoubleSupplier hydraYaw;
    private FrostHydraPayload.Radar radar;

    /**
     * @param hydraYaw where the model of the hydra looks right now
     */
    FrostHydraRadar(FrostHydraZones zones, DoubleSupplier hydraYaw) {
        this.zones = zones;
        this.hydraYaw = hydraYaw;
    }

    void init() {
        VerticalLayout card = new VerticalLayout()
                .setSpacing(ArenaElements.ROW_GAP)
                .setChildOrigin(Relative.TOP_LEFT);
        card.addChild(new Drawing());
        for (Entry entry : entries) {
            card.addChild(entry.row);
        }
        root.addChild(ArenaPlate.around(card, ArenaElements.PLATE_INSET));
        root.attach();
    }

    /**
     * @param payload the things of the fight, {@code null} takes the map away
     */
    void render(FrostHydraPayload.Radar payload) {
        root.setShown(payload != null);
        if (payload == null) {
            // The last picture stays while the map fades away.
            return;
        }
        radar = payload;
        for (Entry entry : entries) {
            long count = count(entry.kind);
            // The lanterns that are out are still lanterns of the arena.
            boolean lanterns = FrostHydraPayload.MARK_LANTERN.equals(entry.kind);
            long all = lanterns ? count + count(FrostHydraPayload.MARK_LANTERN_OUT) : count;
            entry.row.setEnabled(all > 0);
            if (all > 0) {
                entry.text.setValue(ArenaElements.localize(lanterns
                        ? SimulatorI18n.of(entry.key, count, all) : SimulatorI18n.of(entry.key, count)));
            }
        }
    }

    private long count(String kind) {
        return radar.getMarks().stream().filter(mark -> kind.equals(mark.getKind())).count();
    }

    private final class Drawing extends MapCanvas implements ZonePainter {

        private double forwardX;
        private double forwardZ = 1;
        private double scale = 1;
        private final List<Head> heads = new ArrayList<>();

        private Drawing() {
            super(SIZE);
            setSize(new V3(SIZE, SIZE));
            // The hydra does not leave the middle of the arena, and the map is drawn around it.
            addChild(SimulatorTexture.image(HYDRA_HEAD)
                    .setSize(HYDRA_HEAD_SIZE)
                    .setOriginAndAlign(Relative.CENTER));
        }

        @Override
        public void render(double partialTicks, double mouseX, double mouseY) {
            heads.clear();
            super.render(partialTicks, mouseX, mouseY);
            GlStateManager.color(1, 1, 1, (float) getAbsoluteAlpha());
            heads.forEach(head -> Enginex.getClientApi().overlayRenderer()
                    .drawPlayerHeadWithoutColor(head.left, head.top, head.size, head.size, head.profile));
            GlStateManager.color(1, 1, 1, 1);
        }

        @Override
        protected void paint() {
            EntityPlayerSP player = Enginex.getMinecraft().getPlayer();
            if (radar == null || player == null) {
                return;
            }
            double radians = Math.toRadians(player.getRotationYaw());
            forwardX = -Math.sin(radians);
            forwardZ = Math.cos(radians);
            scale = (SIZE / 2 - EDGE) / Math.max(1, radar.getRadius());

            box(0, 0, SIZE, SIZE, FIELD_COLOR);
            disc(SIZE / 2, SIZE / 2, radar.getRadius() * scale, FLOOR_COLOR);
            circle(SIZE / 2, SIZE / 2, radar.getRadius() * scale, 2, WALL_COLOR);
            zones.paint(this);
            radar.getMarks().forEach(this::mark);
            hydra();
            own(player);
            frame(0, 0, SIZE, SIZE);
        }

        private void mark(FrostHydraPayload.Mark mark) {
            double px = screenX(mark.getX(), mark.getZ());
            double py = screenY(mark.getX(), mark.getZ());
            double pulse = System.currentTimeMillis() % 1000 / 1000.0;
            switch (mark.getKind()) {
                case FrostHydraPayload.MARK_LANTERN:
                    dot(px, py, 11, LANTERN_GLOW_COLOR);
                    square(px, py, 5, OUTLINE_COLOR);
                    square(px, py, 3, LANTERN_COLOR);
                    break;
                case FrostHydraPayload.MARK_LANTERN_OUT:
                    square(px, py, 5, LANTERN_OUT_COLOR);
                    square(px, py, 3, OUTLINE_COLOR);
                    break;
                case FrostHydraPayload.MARK_GIFT:
                    dot(px, py, 7, OUTLINE_COLOR);
                    dot(px, py, 5, GIFT_COLOR);
                    break;
                case FrostHydraPayload.MARK_ELF:
                    square(px, py, 5, OUTLINE_COLOR);
                    dot(px, py, 6, ELF_COLOR);
                    break;
                case FrostHydraPayload.MARK_SNOWMAN:
                    square(px, py, 4, OUTLINE_COLOR);
                    square(px, py, 2, SNOWMAN_COLOR);
                    break;
                case FrostHydraPayload.MARK_ALLY:
                    head(mark.getPlayerId(), px, py, HEAD, OUTLINE_COLOR);
                    break;
                case FrostHydraPayload.MARK_ALLY_FROZEN:
                    circle(px, py, HEAD * (0.75 + pulse * 0.5), 2, fade(FROZEN_COLOR, 1 - pulse));
                    head(mark.getPlayerId(), px, py, HEAD, FROZEN_COLOR);
                    break;
                default:
                    break;
            }
        }

        /**
         * The head of a player in a frame, pressed to the edge of the map when it does not fit. The frame is drawn now
         * and the head after all the marks. A player the client does not know is the frame alone.
         */
        private void head(UUID playerId, double px, double py, int size, int color) {
            double reach = size / 2.0 + HEAD_EDGE;
            int left = (int) Math.round(Math.max(reach, Math.min(SIZE - reach, px)) - size / 2.0);
            int top = (int) Math.round(Math.max(reach, Math.min(SIZE - reach, py)) - size / 2.0);
            box(left - HEAD_EDGE, top - HEAD_EDGE, size + HEAD_EDGE * 2, size + HEAD_EDGE * 2, color);
            NetworkPlayerInfo info = Enginex.getClientConnection().getPlayerInfo(playerId);
            if (info != null) {
                heads.add(new Head(info.getGameProfile(), left, top, size));
            }
        }

        /**
         * The arrow by the head of the hydra, where it looks.
         */
        private void hydra() {
            double radians = Math.toRadians(hydraYaw.getAsDouble());
            double lookX = -Math.sin(radians);
            double lookZ = Math.cos(radians);
            double px = screenX(radar.getX(), radar.getZ());
            double py = screenY(radar.getX(), radar.getZ());
            double dx = screenX(radar.getX() + lookX, radar.getZ() + lookZ) - px;
            double dy = screenY(radar.getX() + lookX, radar.getZ() + lookZ) - py;
            double length = Math.max(0.001, Math.hypot(dx, dy));
            double tipX = px + dx / length * HYDRA_ARROW_DISTANCE;
            double tipY = py + dy / length * HYDRA_ARROW_DISTANCE;
            arrow(tipX, tipY, dx / length, dy / length, 10, OUTLINE_COLOR);
            arrow(tipX, tipY, dx / length, dy / length, 7, HYDRA_COLOR);
        }

        /**
         * The player looks up, the map turns around them.
         */
        private void own(EntityPlayerSP player) {
            double px = screenX(player.getX(), player.getZ());
            double py = screenY(player.getX(), player.getZ());
            arrow(px, py - OWN_HEAD * 0.75, 0, -1, 8, OUTLINE_COLOR);
            arrow(px, py - OWN_HEAD * 0.75, 0, -1, 6, OWN_COLOR);
            head(player.getUniqueID(), px, py, OWN_HEAD, OWN_COLOR);
        }

        private double screenX(double worldX, double worldZ) {
            // To the right of a heading is (-forwardZ, forwardX).
            return SIZE / 2 + ((worldX - radar.getX()) * -forwardZ + (worldZ - radar.getZ()) * forwardX) * scale;
        }

        private double screenY(double worldX, double worldZ) {
            return SIZE / 2 - ((worldX - radar.getX()) * forwardX + (worldZ - radar.getZ()) * forwardZ) * scale;
        }

        @Override
        public void zoneDisc(double x, double z, double radius, int color) {
            disc(screenX(x, z), screenY(x, z), radius * scale, color);
        }

        @Override
        public void zoneCircle(double x, double z, double radius, int color) {
            circle(screenX(x, z), screenY(x, z), radius * scale, 2, color);
        }

        @Override
        public void zoneStrip(double x, double z, double toX, double toZ, double width, int color) {
            line(screenX(x, z), screenY(x, z), screenX(toX, toZ), screenY(toX, toZ), width * scale, color);
        }

    }

}
