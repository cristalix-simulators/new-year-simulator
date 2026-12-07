package dev.jhonnik.newyear.abuse;

import dev.jhonnik.newyear.NewYearSound;
import dev.jhonnik.newyear.ui.HudContainer;
import dev.matswuuu.simulator.SimulatorTexture;
import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.xdark.clientapi.render.font.Font;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.animation.Animation;
import gg.cristalix.enginex.animation.easing.EasingFunc;
import gg.cristalix.enginex.color.Color;
import gg.cristalix.enginex.color.palette.Palette;
import gg.cristalix.enginex.element.Container;
import gg.cristalix.enginex.element.Rectangle;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.carved.CarvedRectangle;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;
import gg.cristalix.enginex.math.util.MathUtil;
import gg.cristalix.enginex.render.context.type.PostOverlay;
import gg.cristalix.enginex.sound.SoundPlayer;
import gg.cristalix.enginex.util.TextUtil;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * The won event above the middle of the screen. A label slides in, the strip of the event pops in twice as big with
 * two golden flashes and a burst of sparks, slow rays turn behind it, a shine runs over it and small stars twinkle
 * around it, and what the event does stands on a dark plate under it. It comes with the sound of the event and fades
 * after a while.
 */
final class AbuseStartSplash {

    /**
     * The strip of the roulette is 256x32, here it is twice as big and keeps its pixels sharp.
     */
    private static final double STRIP_WIDTH = 512;
    private static final double STRIP_HEIGHT = 64;
    private static final double FRAME_PADDING = 4;
    private static final double PLATE_WIDTH = STRIP_WIDTH + FRAME_PADDING * 2;
    private static final double PLATE_HEIGHT = STRIP_HEIGHT + FRAME_PADDING * 2;
    private static final double TEXT_SCALE = 2;
    private static final double TITLE_ROOM = STRIP_WIDTH - 16;
    private static final double LABEL_HEIGHT = 32;
    private static final double GAP = 10;
    private static final double INSET = 14;
    /**
     * The bottom of the splash is this much above the middle of the screen, the crosshair stays free.
     */
    private static final double ABOVE_CROSSHAIR = 48;

    private static final double SHOW_SECONDS = 0.25;
    private static final double POP_SECONDS = 0.45;
    private static final double POP_FROM = 0.6;
    private static final double LABEL_SLIDE = 16;
    private static final double LABEL_PULSE_SECONDS = 0.3;
    private static final double LABEL_PULSE = 0.08;
    private static final double FLASH_SECONDS = 0.7;
    private static final double SECOND_FLASH_DELAY = 0.18;
    private static final double FLASH_GROWTH = 0.18;
    private static final double FLASH_ALPHA = 0.6;
    private static final double DESCRIPTION_DELAY = 0.35;
    private static final double DESCRIPTION_SLIDE = 10;
    private static final double HOLD_SECONDS = 4.5;
    private static final double HIDE_SECONDS = 0.35;
    private static final double HIDE_LIFT = 12;

    private static final int RAYS = 12;
    private static final double RAY_WIDTH = 4;
    private static final double RAY_LENGTH = 620;
    private static final double RAY_ALPHA = 0.1;
    private static final double RAY_TURN = 30;

    private static final int SPARKS = 26;
    private static final double SPARK_SECONDS = 1.1;
    private static final double SPARK_REACH = 300;
    private static final double SPARK_FLATNESS = 0.45;

    private static final int STARS = 10;
    private static final double STAR_TWINKLES_PER_SECOND = 0.9;

    private static final double SHINE_WIDTH = 40;
    private static final double SHINE_SECONDS = 0.7;
    private static final double SHINE_ALPHA = 0.3;
    private static final double[] SHINE_DELAYS = {POP_SECONDS, POP_SECONDS + 2.2};

    private static final Color[] SPARK_COLORS = {Palette.YELLOW_LIGHT, Palette.WHITE, Palette.YELLOW_LIGHT};

    private final String labelKey;
    private final HudContainer container = new HudContainer();
    private final Random random = new Random();

    private Container splash;

    /**
     * @param labelKey i18n key of the label over the strip
     */
    AbuseStartSplash(String labelKey) {
        this.labelKey = labelKey;
    }

    void init() {
        container.setSize(new V3(1, 1));
        container.setOriginAndAlign(Relative.CENTER);
        container.setPos(new V3(0, -ABOVE_CROSSHAIR));
        Enginex.getMinecraft().execute(() -> PostOverlay.add(container));
    }

    /**
     * @param title       i18n key or text of the name of the event
     * @param banner      the strip of the event, empty or {@code null} for none
     * @param description i18n key or text of what the event does, empty or {@code null} for none
     * @param sound       file of the sound of the event, empty or {@code null} for the default one
     */
    void show(String title, String banner, String description, String sound) {
        clear();

        Text label = new Text()
                .setFont(Font.MINECRAFT_FIVE)
                .setScale(TEXT_SCALE)
                .setColor(Palette.YELLOW_LIGHT)
                .setOriginAndAlign(Relative.TOP);
        label.setValue(TextUtil.getLocalizedText(labelKey));

        double plateCenter = LABEL_HEIGHT + GAP + PLATE_HEIGHT / 2;
        Container rays = rays(plateCenter);
        Container plate = plate(title, banner, plateCenter);
        Container sparks = new Container().setOrigin(Relative.CENTER).setAlign(Relative.TOP).setPos(new V3(0, plateCenter));
        Container stars = new Container().setOrigin(Relative.CENTER).setAlign(Relative.TOP).setPos(new V3(0, plateCenter));

        double height = LABEL_HEIGHT + GAP + PLATE_HEIGHT;
        CarvedRectangle descriptionPlate = null;
        if (description != null && !description.isEmpty()) {
            Text descriptionText = new Text()
                    .setAutoSkip(STRIP_WIDTH - INSET * 2)
                    .setColor(AbstractMenu.TEXT_PRIMARY)
                    .setOriginAndAlign(Relative.CENTER);
            descriptionText.setValue(TextUtil.getLocalizedText(description));
            double width = even(Math.min(STRIP_WIDTH, descriptionText.getSizeX() + INSET * 2));
            double plateHeight = even(descriptionText.getSizeY() + INSET * 2);
            descriptionPlate = new CarvedRectangle()
                    .setSize(new V3(width, plateHeight))
                    .setCarveSize(4)
                    .setColor(AbstractMenu.SURFACE_DIM)
                    .setOriginAndAlign(Relative.TOP)
                    .setPos(new V3(0, height + GAP))
                    .setAlpha(0)
                    .addChild(descriptionText);
            height += GAP + plateHeight;
        }

        Container shown = new Container()
                .setSize(new V3(PLATE_WIDTH, height))
                .setOrigin(Relative.BOTTOM)
                .setAlign(Relative.CENTER)
                .setAlpha(0)
                .addChild(rays, sparks, plate, stars, label);
        if (descriptionPlate != null) {
            shown.addChild(descriptionPlate);
        }
        splash = shown;
        container.addChild(shown);

        SoundPlayer.play(sound == null || sound.isEmpty() ? NewYearSound.SUCCESS : NewYearSound.url(sound), 0.6f, 1.0f);

        Animation.play(shown, "show", SHOW_SECONDS, Container::setAlpha);
        Animation.play(label, "slide", POP_SECONDS, Animation.DEFAULT_OUT_ANIMATION,
                (element, progress) -> element.setPosY(MathUtil.lerp(-LABEL_SLIDE, 0, progress)));
        Animation.play(label, "pulse", LABEL_PULSE_SECONDS, POP_SECONDS, (element, progress) -> {
            double scale = TEXT_SCALE * (1 + LABEL_PULSE * Math.sin(Math.PI * progress));
            element.setScale(new V3(scale, scale, 1));
        });
        Animation.play(plate, "pop", POP_SECONDS, EasingFunc.EASE_OUT_BACK, (element, progress) -> {
            double scale = MathUtil.lerp(POP_FROM, 1, progress);
            element.setScale(new V3(scale, scale, 1));
        });
        burst(sparks);
        twinkle(stars);
        if (descriptionPlate != null) {
            double top = descriptionPlate.getPos().getY();
            Animation.play(descriptionPlate, "show", SHOW_SECONDS, DESCRIPTION_DELAY, Animation.DEFAULT_OUT_ANIMATION,
                    (element, progress) -> {
                        element.setAlpha(progress);
                        element.setPosY(top + DESCRIPTION_SLIDE * (1 - progress));
                    });
        }
        Animation.play(shown, "hide", HIDE_SECONDS, HOLD_SECONDS, Animation.DEFAULT_IN_ANIMATION,
                (element, progress) -> {
                    element.setAlpha(1 - progress);
                    element.setPosY(-HIDE_LIFT * progress);
                })
                .onComplete(element -> {
                    if (splash == element) {
                        clear();
                    }
                });
    }

    /**
     * Thin rays behind the strip that come in with it and turn slowly while the splash is seen.
     */
    private static Container rays(double center) {
        Container rays = new Container()
                .setOrigin(Relative.CENTER)
                .setAlign(Relative.TOP)
                .setPos(new V3(0, center))
                .setAlpha(0);
        for (int index = 0; index < RAYS; index++) {
            rays.addChild(new Rectangle()
                    .setSize(new V3(RAY_WIDTH, RAY_LENGTH))
                    .setOriginAndAlign(Relative.CENTER)
                    .setRotation(new V3(0, 0, index * 180.0 / RAYS))
                    .setColor(Palette.YELLOW_LIGHT.alpha(RAY_ALPHA))
                    .setInteractive(false));
        }
        Animation.play(rays, "turn", SHOW_SECONDS + HOLD_SECONDS + HIDE_SECONDS, EasingFunc.LINEAR, (element, progress) -> {
            element.setRotation(new V3(0, 0, RAY_TURN * progress));
            element.setAlpha(Math.min(1, progress * 8));
        });
        return rays;
    }

    /**
     * The strip in a golden frame with two flashes behind it and a shine that runs over it.
     */
    private static Container plate(String title, String banner, double center) {
        CarvedRectangle frame = new CarvedRectangle()
                .setSize(new V3(PLATE_WIDTH, PLATE_HEIGHT))
                .setCarveSize(4)
                .setOriginAndAlign(Relative.CENTER)
                .setInteractive(false);
        frame.setColor(AbstractMenu.SURFACE_RAISED);
        frame.setOutlineColor(Palette.YELLOW_LIGHT);

        Container plate = new Container()
                .setSize(new V3(PLATE_WIDTH, PLATE_HEIGHT))
                .setOrigin(Relative.CENTER)
                .setAlign(Relative.TOP)
                .setPos(new V3(0, center));
        plate.addChild(flash(0), flash(SECOND_FLASH_DELAY), frame, strip(title, banner));
        return plate;
    }

    private static CarvedRectangle flash(double delay) {
        CarvedRectangle flash = new CarvedRectangle()
                .setSize(new V3(PLATE_WIDTH, PLATE_HEIGHT))
                .setCarveSize(4)
                .setColor(Palette.YELLOW_LIGHT)
                .setOriginAndAlign(Relative.CENTER)
                .setInteractive(false)
                .setAlpha(0);
        Animation.play(flash, "flash", FLASH_SECONDS, POP_SECONDS / 2 + delay, Animation.DEFAULT_OUT_ANIMATION,
                (element, progress) -> {
                    double scale = 1 + FLASH_GROWTH * progress;
                    element.setScale(new V3(scale, scale, 1));
                    element.setAlpha(FLASH_ALPHA * (1 - progress));
                });
        return flash;
    }

    /**
     * The strip of the event with its name over it, drawn like a row of the roulette.
     */
    private static Container strip(String title, String banner) {
        Container strip = new Container()
                .setSize(new V3(STRIP_WIDTH, STRIP_HEIGHT))
                .setOriginAndAlign(Relative.CENTER);
        CarvedRectangle plate = new CarvedRectangle()
                .setSize(new V3(STRIP_WIDTH, STRIP_HEIGHT))
                .setCarveSize(2);
        plate.setColor(AbstractMenu.SURFACE_DIVIDER);
        strip.addChild(plate);
        if (banner != null && !banner.trim().isEmpty()) {
            strip.addChild(
                    SimulatorTexture.image(SimulatorTexture.register(banner))
                            .setSize(new V3(STRIP_WIDTH, STRIP_HEIGHT, 1)),
                    new Rectangle()
                            .setSize(new V3(STRIP_WIDTH, STRIP_HEIGHT))
                            .setColor(Palette.BLACK_62)
            );
        }

        for (double delay : SHINE_DELAYS) {
            Rectangle shine = new Rectangle()
                    .setSize(new V3(SHINE_WIDTH, STRIP_HEIGHT))
                    .setColor(Palette.WHITE)
                    .setInteractive(false)
                    .setAlpha(0);
            strip.addChild(shine);
            Animation.play(shine, "shine", SHINE_SECONDS, delay, Animation.DEFAULT_OUT_ANIMATION, (element, progress) -> {
                element.setPosX((STRIP_WIDTH - SHINE_WIDTH) * progress);
                element.setAlpha(SHINE_ALPHA * Math.sin(Math.PI * progress));
            });
        }

        String name = TextUtil.getLocalizedText(title);
        Text text = new Text()
                .setFont(Font.MINECRAFT_FIVE)
                .setScale(TEXT_SCALE)
                .setColor(Palette.YELLOW_LIGHT)
                .setOriginAndAlign(Relative.CENTER);
        text.setValue(name);
        // The same rule as in the roulette: a name too long for the capitals is written in the common font.
        if (text.getSizeX() * TEXT_SCALE > TITLE_ROOM) {
            text.setFont(Font.DEFAULT);
            text.setValue(name);
        }
        strip.addChild(text);
        return strip;
    }

    /**
     * Sparks fly out of the strip in every direction as it pops in, slow down and go out.
     */
    private void burst(Container sparks) {
        for (int index = 0; index < SPARKS; index++) {
            double angle = Math.PI * 2 * (index + random.nextDouble() * 0.6) / SPARKS;
            double reach = SPARK_REACH * (0.55 + random.nextDouble() * 0.45);
            double x = Math.cos(angle) * reach;
            double y = Math.sin(angle) * reach * SPARK_FLATNESS;
            double size = index % 3 == 0 ? 6 : 4;
            double spin = (random.nextBoolean() ? 1 : -1) * (180 + random.nextDouble() * 180);
            double seconds = SPARK_SECONDS * (0.75 + random.nextDouble() * 0.25);
            Rectangle spark = new Rectangle()
                    .setSize(new V3(size, size))
                    .setOriginAndAlign(Relative.CENTER)
                    .setColor(SPARK_COLORS[index % SPARK_COLORS.length])
                    .setInteractive(false)
                    .setAlpha(0);
            sparks.addChild(spark);
            Animation.play(spark, "spark", seconds, POP_SECONDS / 3, Animation.DEFAULT_OUT_ANIMATION,
                    (element, progress) -> {
                        element.setPos(new V3(x * progress, y * progress));
                        element.setRotation(new V3(0, 0, 45 + spin * progress));
                        element.setAlpha(progress < 0.6 ? 1 : (1 - progress) / 0.4);
                    });
        }
    }

    /**
     * Small stars along the frame that light up and go out one after another while the splash is seen.
     */
    private void twinkle(Container stars) {
        List<Rectangle> shown = new ArrayList<>();
        List<Double> phases = new ArrayList<>();
        for (int index = 0; index < STARS; index++) {
            boolean side = index % 2 == 0;
            double along = (random.nextDouble() - 0.5) * (side ? PLATE_WIDTH : PLATE_HEIGHT);
            double across = (random.nextBoolean() ? 1 : -1)
                    * ((side ? PLATE_HEIGHT : PLATE_WIDTH) / 2 + 6 + random.nextDouble() * 10);
            Rectangle star = new Rectangle()
                    .setSize(new V3(4, 4))
                    .setOriginAndAlign(Relative.CENTER)
                    .setPos(side ? new V3(along, across) : new V3(across, along))
                    .setRotation(new V3(0, 0, 45))
                    .setColor(Palette.WHITE)
                    .setInteractive(false)
                    .setAlpha(0);
            stars.addChild(star);
            shown.add(star);
            phases.add(random.nextDouble());
        }
        double seconds = SHOW_SECONDS + HOLD_SECONDS;
        Animation.play(stars, "twinkle", seconds, POP_SECONDS, EasingFunc.LINEAR, (element, progress) -> {
            double time = progress * seconds * STAR_TWINKLES_PER_SECOND;
            for (int index = 0; index < shown.size(); index++) {
                double wave = Math.sin(Math.PI * 2 * (time + phases.get(index)));
                double light = Math.max(0, wave);
                double scale = 0.6 + 0.8 * light;
                shown.get(index).setAlpha(light * light);
                shown.get(index).setScale(new V3(scale, scale, 1));
            }
        });
    }

    private static double even(double value) {
        return Math.ceil(value / 2) * 2;
    }

    void clear() {
        if (splash != null) {
            Animation.stop(splash);
            container.removeChild(splash);
            splash = null;
        }
    }

}
