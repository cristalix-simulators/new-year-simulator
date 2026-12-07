package dev.jhonnik.newyear.abuse.banner;

import dev.jhonnik.newyear.abuse.AbuseBannerData;
import dev.matswuuu.simulator.element.CompoundDisplay;
import dev.matswuuu.simulator.util.MessageUtils;
import dev.matswuuu.simulator.util.VisualUtils;
import dev.matswuuu.simulator.visual.VisualObject;
import dev.matswuuu.simulator.visual.donate.DonateButton;
import dev.matswuuu.simulator.visual.donate.DonateButtonData;
import dev.xdark.clientapi.render.font.Font;
import gg.cristalix.enginex.color.palette.Palette;
import gg.cristalix.enginex.element.Container;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.event.tick.PreRenderEvent;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;
import gg.cristalix.enginex.util.TextUtil;
import lombok.Getter;

import java.util.UUID;

/**
 * The world banner displays the event status, name and countdown directly over the wall.
 * The purchase button remains a separate world element so it can be aimed at.
 */
public class AbuseBannerElement extends Container implements VisualObject {

    /**
     * Units of the world, sixteenths of a block, to a unit of the banner.
     */
    private static final double WORLD_SCALE = 0.4;
    // With the button under it the banner is four and a half blocks high, the wall behind it is five.
    private static final V3 SIZE = new V3(192, 136);
    private static final double TEXT_WIDTH = 184;
    private static final double TITLE_LINE_HEIGHT = 20;
    /**
     * A multiplier at the end of the name of an event, such as x2.
     */
    private static final String MULTIPLIER = "(?<= )([xXхХ]\\d+)$";
    private static final double TIME_LINE_HEIGHT = 20;
    private static final double TIME_SCALE = 2;
    private static final double TIME_HEIGHT = TIME_LINE_HEIGHT * TIME_SCALE;
    private static final double LINE_GAP = 4;
    private static final double ITEM_GAP = 10;
    private static final double ITEM_SIZE = 90;
    private static final double TEXT_LAYER = -1;
    private static final double ITEM_LAYER = -1.5;
    private static final V3 BUTTON_SIZE = new V3(4.5, 0.9);
    /**
     * Blocks from the map point down to the bottom of the banner, the banner grows up from there.
     */
    private static final double BOTTOM_DEPTH = 1.75;
    /**
     * Blocks from the bottom of the banner down to the middle of the button.
     */
    private static final double BUTTON_GAP = 3 / 16.0 + BUTTON_SIZE.getY() / 2;

    @Getter
    private final UUID objectId;
    @Getter
    private final DonateButton button;

    private final Text state = new Text()
            .setFont(Font.MINECRAFT_FIVE)
            .setLineHeight(16)
            .setOriginAndAlign(Relative.TOP);
    private final Text title = new Text()
            .setFont(Font.MINECRAFT_TEN_V2)
            .setLineHeight(TITLE_LINE_HEIGHT)
            .setColor(Palette.WHITE)
            .setOriginAndAlign(Relative.TOP);
    private final Text time = new Text()
            .setFont(Font.MINECRAFT_TEN_V2)
            .setLineHeight(TIME_LINE_HEIGHT)
            .setScale(TIME_SCALE)
            .setColor(Palette.WHITE)
            .setOriginAndAlign(Relative.TOP);
    private final CompoundDisplay item = new CompoundDisplay();

    private AbuseBannerData data;
    private long endTime;
    private long shownSeconds = -1;

    AbuseBannerElement(UUID objectId) {
        this.objectId = objectId;
        this.button = new DonateButton(objectId);

        setSize(SIZE);
        setScale(WORLD_SCALE);
        setOrigin(new V3(0.5, 0.5, 0.5));

        item.setSize(new V3(ITEM_SIZE, ITEM_SIZE))
                .setOriginAndAlign(Relative.TOP);

        addChild(state, title, time, item);
        registerEvent(PreRenderEvent.class, event -> updateTimer());
    }

    void apply(AbuseBannerData data) {
        this.data = data;
        V3 rotation = MessageUtils.from(data.getRotation());
        V3 position = MessageUtils.from(data.getPos());
        double bottom = position.getY() - BOTTOM_DEPTH;
        setRotation(rotation);
        setPos(new V3(position.getX(), bottom + SIZE.getY() * WORLD_SCALE / 32, position.getZ()));
        setRenderSize(VisualUtils.worldSize(SIZE, rotation));

        endTime = data.getRemainingMillis() > 0 ? System.currentTimeMillis() + data.getRemainingMillis() : 0;
        shownSeconds = -1;
        time.setValue("");
        if (endTime > 0) {
            show(data.getCaption(), data.getTitle(), true);
        } else {
            show(data.getExpiredCaption(), data.getExpiredTitle(), false);
        }
        updateTimer();

        DonateButtonData buttonData = new DonateButtonData();
        buttonData.setId(objectId);
        buttonData.setSize(new double[]{BUTTON_SIZE.getX(), BUTTON_SIZE.getY()});
        buttonData.setPos(new double[]{position.getX(), bottom - BUTTON_GAP, position.getZ()});
        buttonData.setRotation(data.getRotation());
        buttonData.setPrice(data.getPrice());
        buttonData.setDiscount(data.getDiscount());
        button.applyData(buttonData);
    }

    private void updateTimer() {
        if (endTime == 0) return;

        long seconds = Math.max(0, (endTime - System.currentTimeMillis() + 999) / 1000);
        if (seconds == shownSeconds) return;
        shownSeconds = seconds;

        if (seconds == 0) {
            endTime = 0;
            show(data.getExpiredCaption(), data.getExpiredTitle(), false);
            return;
        }
        time.setValue(seconds >= 3600
                ? String.format("%d:%02d:%02d", seconds / 3600, seconds / 60 % 60, seconds % 60)
                : String.format("%02d:%02d", seconds / 60, seconds % 60));
    }

    /**
     * Puts the lines that have something to say one under another and gives the item the rest of the banner.
     */
    private void show(String caption, String name, boolean timed) {
        double y = 0;
        state.setEnabled(caption != null);
        if (caption != null) {
            state.setColor(data.isRunning() ? Palette.GREEN_LIGHT : Palette.YELLOW_LIGHT);
            wrap(state, TextUtil.getLocalizedText(caption));
            state.setPos(new V3(0, y, TEXT_LAYER));
            y += state.getSizeY();
        }

        title.setEnabled(name != null);
        if (name != null) {
            if (caption != null) y += LINE_GAP;
            wrap(title, TextUtil.getLocalizedText(name).replaceAll(MULTIPLIER, "\u00a7e$1"));
            title.setPos(new V3(0, y, TEXT_LAYER));
            y += title.getSizeY();
        }

        time.setEnabled(timed);
        double timerTop = SIZE.getY() - TIME_HEIGHT;
        time.setPos(new V3(0, timerTop, TEXT_LAYER));

        double itemTop = y > 0 ? y + ITEM_GAP : 0;
        double itemBottom = timed ? timerTop - LINE_GAP : SIZE.getY();
        double room = Math.max(0, itemBottom - itemTop);
        double size = Math.floor(Math.min(ITEM_SIZE, room) / 2) * 2;
        item.setEnabled(size > 0);
        item.setSize(new V3(size, size));
        item.setPos(new V3(0, itemTop + Math.floor((room - size) / 2), ITEM_LAYER));
        item.apply(data.getDisplay());
    }

    /**
     * Words that do not fit go to the next line.
     */
    private static void wrap(Text text, String value) {
        StringBuilder lines = new StringBuilder();
        for (String paragraph : value.split("\n")) {
            String line = "";
            String color = "";
            for (String word : paragraph.split(" ")) {
                String longer = line.isEmpty() ? word : line + " " + word;
                text.setValue(longer);
                if (!line.isEmpty() && text.getSizeX() > TEXT_WIDTH) {
                    lines.append(line).append('\n');
                    int at = line.lastIndexOf('\u00a7');
                    color = at < 0 || at + 1 >= line.length() ? color : line.substring(at, at + 2);
                    line = color + word;
                } else {
                    line = longer;
                }
            }
            lines.append(line).append('\n');
        }
        text.setValue(lines.substring(0, Math.max(0, lines.length() - 1)));
    }

}
