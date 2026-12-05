package dev.jhonnik.newyear.event.hydra;

import dev.jhonnik.newyear.event.common.ArenaElements;
import dev.jhonnik.newyear.event.common.HudAnchor;
import dev.jhonnik.newyear.event.common.MapCanvas;
import dev.jhonnik.newyear.i18n.NewYearI18n;
import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.xdark.clientapi.entity.EntityPlayerSP;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.color.Color;
import gg.cristalix.enginex.color.palette.Palette;
import gg.cristalix.enginex.element.Container;
import gg.cristalix.enginex.element.carved.CarvedRectangle;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;

import java.util.function.DoubleSupplier;

/**
 * The map of the hydra fight in the top left corner: the whole arena with the hydra in the middle, turned with the
 * player, so up on the map is straight ahead. It shows where the hydra looks, the zones of its attacks, the lanterns,
 * the gifts, its helpers and the team mates, the frozen ones with a ring that calls for help. Under the map is the
 * legend: every kind of thing that is on the map now with its mark and its number.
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
    private static final int ALLY_COLOR = Palette.GREEN_LIGHT.getDecimal(1);
    private static final int FROZEN_COLOR = Palette.CYAN_LIGHT.getDecimal(1);
    private static final int OWN_COLOR = Palette.WHITE.getDecimal(1);

    /**
     * A line of the legend: the things of one kind, counted together.
     */
    private static final class Entry {

        private final String key;
        /**
         * The kind of the marks that are counted, {@code null} for a line that is always there.
         */
        private final String kind;
        private final Container row;
        private final Text text = new Text()
                .setColor(AbstractMenu.TEXT_HOVER)
                .setOriginAndAlign(Relative.LEFT)
                .setPos(new V3(LEGEND_TEXT_X, 0));

        private Entry(String key, String kind, Color color) {
            this.key = key;
            this.kind = kind;
            CarvedRectangle swatch = ArenaElements.plate(SWATCH, SWATCH, ArenaElements.SMALL_CARVE, color);
            swatch.setOriginAndAlign(Relative.LEFT);
            this.row = new Container()
                    .setSize(new V3(SIZE, LEGEND_ROW))
                    .addChild(swatch, text);
        }
    }

    private final HudAnchor root = new HudAnchor(Relative.TOP_LEFT, ArenaElements.MARGIN, ArenaElements.MARGIN);
    private final Entry[] entries = {
            new Entry(NewYearI18n.FROST_HYDRA_RADAR_HYDRA, null, Palette.PURPLE_LIGHT),
            new Entry(NewYearI18n.FROST_HYDRA_RADAR_LANTERNS, FrostHydraPayload.MARK_LANTERN, Palette.ORANGE_LIGHT),
            new Entry(NewYearI18n.FROST_HYDRA_RADAR_ELVES, FrostHydraPayload.MARK_ELF, Palette.RED_LIGHT),
            new Entry(NewYearI18n.FROST_HYDRA_RADAR_SNOWMEN, FrostHydraPayload.MARK_SNOWMAN, Palette.WHITE),
            new Entry(NewYearI18n.FROST_HYDRA_RADAR_ALLIES, FrostHydraPayload.MARK_ALLY, Palette.GREEN_LIGHT),
            new Entry(NewYearI18n.FROST_HYDRA_RADAR_FROZEN, FrostHydraPayload.MARK_ALLY_FROZEN, Palette.CYAN_LIGHT),
            new Entry(NewYearI18n.FROST_HYDRA_RADAR_GIFTS, FrostHydraPayload.MARK_GIFT, Palette.YELLOW_LIGHT)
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
        VerticalLayout card = ArenaElements.card();
        card.addChild(new Drawing());
        for (Entry entry : entries) {
            card.addChild(entry.row);
        }
        root.addChild(card);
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
            if (entry.kind == null) {
                entry.text.setValue(ArenaElements.localize(entry.key));
                continue;
            }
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

        private Drawing() {
            super(SIZE);
            setSize(new V3(SIZE, SIZE));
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
                    dot(px, py, 7, OUTLINE_COLOR);
                    dot(px, py, 5, ALLY_COLOR);
                    break;
                case FrostHydraPayload.MARK_ALLY_FROZEN:
                    circle(px, py, 6 + pulse * 8, 2, fade(FROZEN_COLOR, 1 - pulse));
                    dot(px, py, 8, OUTLINE_COLOR);
                    dot(px, py, 6, FROZEN_COLOR);
                    break;
                default:
                    break;
            }
        }

        /**
         * The hydra: a big arrow where it looks.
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
            disc(px, py, 10, OUTLINE_COLOR);
            disc(px, py, 8, HYDRA_COLOR);
            arrow(px + dx / length * 13, py + dy / length * 13, dx / length, dy / length, 10, OUTLINE_COLOR);
            arrow(px + dx / length * 13, py + dy / length * 13, dx / length, dy / length, 7, HYDRA_COLOR);
        }

        /**
         * The player looks up, the map turns around them.
         */
        private void own(EntityPlayerSP player) {
            double px = screenX(player.getX(), player.getZ());
            double py = screenY(player.getX(), player.getZ());
            arrow(px, py - 1, 0, -1, 12, OUTLINE_COLOR);
            arrow(px, py, 0, -1, 9, OWN_COLOR);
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
