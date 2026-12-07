package dev.jhonnik.newyear.patron;

import dev.jhonnik.newyear.i18n.NewYearI18n;
import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.xdark.clientapi.render.font.Font;
import gg.cristalix.enginex.color.Color;
import gg.cristalix.enginex.color.palette.Palette;
import gg.cristalix.enginex.element.Container;
import gg.cristalix.enginex.element.Rectangle;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;
import gg.cristalix.enginex.event.component.SocialsUpdateStateEvent;
import gg.cristalix.enginex.event.tick.PreTransformEvent;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;
import gg.cristalix.enginex.util.TextUtil;

import java.util.Locale;
import java.util.Objects;

/**
 * The card that shows over a podium of the patrons while the player looks at it, built like the other HUDs of the
 * project: the slot in its own color, the name, the rarity, the bonuses one under another and the line with the key
 * that does something with the podium. The frame and the divider take the color of the rarity. It is only shown,
 * nothing on it can be pressed.
 */
final class PatronHoverCard extends VerticalLayout {

    private static final double RIGHT_MARGIN = -16;
    private static final double INNER_WIDTH = 300;
    // The client wraps text by its own units, which are half of the element units.
    private static final double TEXT_WIDTH = INNER_WIDTH / 2;
    private static final double DIVIDER_HEIGHT = 2;
    private static final double CAPTION_HEIGHT = 16;
    private static final double NAME_HEIGHT = 24;
    private static final double NAME_SCALE = 1.16;
    private static final double ROW_HEIGHT = 16;
    private static final double ACTION_INDENT = 20;
    private static final double BONUS_GAP = 4;
    private static final int MAX_BONUSES = 8;
    private static final double FADE_NANOS = 160_000_000.0;
    private static final long ERROR_NANOS = 3_000_000_000L;
    private static final String RIGHT_CLICK = "\uE3FF";

    private final Text slot = new Text()
            .setFont(Font.MINECRAFT_FIVE)
            .setOriginAndAlign(Relative.LEFT);
    private final Container slotRow = new Container()
            .setSize(new V3(INNER_WIDTH, CAPTION_HEIGHT))
            .addChild(slot);
    private final Text name = new Text()
            .setClientAutoSkip(TEXT_WIDTH)
            .setColor(AbstractMenu.TEXT_PRIMARY);
    private final Container nameRow = new Container()
            .setSize(new V3(INNER_WIDTH, NAME_HEIGHT))
            .addChild(name);
    private final Text rarity = new Text()
            .setOriginAndAlign(Relative.LEFT);
    private final Container rarityRow = new Container()
            .setSize(new V3(INNER_WIDTH, ROW_HEIGHT))
            .addChild(rarity);
    private final Rectangle divider = new Rectangle()
            .setSize(new V3(INNER_WIDTH, DIVIDER_HEIGHT));
    private final Text[] bonuses = new Text[MAX_BONUSES];
    private final VerticalLayout bonusList = new VerticalLayout()
            .setSpacing(BONUS_GAP)
            .setChildOrigin(Relative.TOP_LEFT);
    private final Text key = new Text(RIGHT_CLICK)
            .setColor(Palette.WHITE)
            .setOriginAndAlign(Relative.LEFT);
    private final Text action = new Text()
            .setClientAutoSkip((INNER_WIDTH - ACTION_INDENT) / 2)
            .setOriginAndAlign(Relative.LEFT)
            .setPos(new V3(ACTION_INDENT, 0));
    private final Rectangle actionDivider = new Rectangle()
            .setColor(AbstractMenu.SURFACE_DIVIDER)
            .setSize(new V3(INNER_WIDTH, DIVIDER_HEIGHT));
    private final Container actionRow = new Container()
            .setSize(new V3(INNER_WIDTH, ROW_HEIGHT));

    private PatronPayload.Podium shown;
    private String error;
    private long errorUntil;
    private boolean errored;
    private long appearedAt;

    PatronHoverCard() {
        setInset(14);
        setSpacing(10);
        setCarveSize(4);
        setColor(AbstractMenu.SURFACE_DIM);
        setOriginAndAlign(Relative.RIGHT);
        setChildOrigin(Relative.TOP_LEFT);
        setInteractive(false);
        setSkipRenderWhenPlayerListOpen(true);
        setSkipRenderWhenDebugInfoOpen(true);
        setEnabled(false);

        for (int index = 0; index < MAX_BONUSES; index++) {
            bonuses[index] = new Text()
                    .setClientAutoSkip(TEXT_WIDTH)
                    .setColor(AbstractMenu.TEXT_PRIMARY);
            bonusList.addChild(bonuses[index]);
        }
        actionRow.addChild(key, action);
        addChild(slotRow, nameRow, rarityRow, divider, bonusList, actionDivider, actionRow);

        registerEvent(SocialsUpdateStateEvent.class, event -> setPosX(event.isMenuOpened()
                ? event.getOffset() : RIGHT_MARGIN));
        registerEvent(PreTransformEvent.class, event -> fade());
    }

    /**
     * Shows the card for a podium, or changes what it says.
     */
    void show(PatronPayload.Podium data) {
        if (!isEnabled()) {
            appearedAt = System.nanoTime();
            setEnabled(true);
        }
        boolean hasError = error != null && System.nanoTime() < errorUntil;
        if (!hasError) {
            error = null;
        }
        if (Objects.equals(shown, data) && errored == hasError) {
            return;
        }
        shown = data;
        errored = hasError;
        render(data, hasError);
    }

    void hide() {
        setEnabled(false);
    }

    void showError(String message) {
        error = plain(message);
        errorUntil = System.nanoTime() + ERROR_NANOS;
        shown = null;
    }

    private void render(PatronPayload.Podium data, boolean hasError) {
        boolean occupied = !data.isEmpty();
        Color slotColor = data.getSlot() == 0 ? AbstractMenu.ACCENT_HOVER
                : data.getSlot() == 1 ? AbstractMenu.SUCCESS_HOVER : Palette.YELLOW_LIGHT;
        Color accent = occupied ? PatronManager.rarityColor(data.getRarity()) : slotColor;

        String slotName = TextUtil.getLocalizedText(data.getSlot() == 0 ? NewYearI18n.PATRON_PATRON_MANAGER_MAIN_SLOT
                : data.getSlot() == 1 ? NewYearI18n.PATRON_PATRON_MANAGER_QUEST_SLOT
                : NewYearI18n.PATRON_PATRON_MANAGER_DONATE_SLOT);
        slot.setValue(slotName.toUpperCase(Locale.ROOT));
        slot.setColor(slotColor);
        setOutlineColor(accent);
        divider.setColor(accent);

        // The name of a patron is the title of the card, the state of an empty slot is only a line.
        double scale = occupied ? NAME_SCALE : 1;
        name.setScale(scale);
        name.setClientAutoSkip(TEXT_WIDTH / scale);
        name.setValue(occupied ? plain(data.getDisplayName()) : TextUtil.getLocalizedText(data.isUnlocked()
                ? NewYearI18n.PATRON_PATRON_MANAGER_SLOT_FREE : NewYearI18n.PATRON_PATRON_MANAGER_SLOT_LOCKED));
        name.setColor(occupied || data.isUnlocked() ? AbstractMenu.TEXT_PRIMARY : AbstractMenu.TEXT_MUTED);

        rarityRow.setEnabled(occupied);
        divider.setEnabled(occupied);
        bonusList.setEnabled(occupied);
        if (occupied) {
            rarity.setValue(plain(data.getRarity()));
            rarity.setColor(accent);
            showBonuses(data);
        }

        String value = hasError ? error
                : TextUtil.getLocalizedText(!data.isUnlocked()
                ? data.getSlot() == 2 ? NewYearI18n.PATRON_PATRON_MANAGER_OPEN_SLOT
                : NewYearI18n.PATRON_PATRON_MANAGER_VIEW_CONDITIONS
                : data.isEmpty() ? NewYearI18n.PATRON_PATRON_MANAGER_SELECT_PATRON
                : NewYearI18n.PATRON_PATRON_MANAGER_UNLOCK_PATRON);
        action.setValue(value);
        action.setColor(hasError ? AbstractMenu.DANGER_HOVER : AbstractMenu.TEXT_PRIMARY);
    }

    /**
     * One bonus to a line, so the lines of a bonus that is long do not run into the next one.
     */
    private void showBonuses(PatronPayload.Podium data) {
        int shownCount = 0;
        if (data.getStats() != null) {
            for (String stat : data.getStats()) {
                if (stat != null && !stat.trim().isEmpty() && shownCount < MAX_BONUSES) {
                    bonuses[shownCount].setValue(TextUtil.getLocalizedText(stat));
                    bonuses[shownCount++].setEnabled(true);
                }
            }
        }
        if (shownCount == 0) {
            bonuses[0].setValue(TextUtil.getLocalizedText(NewYearI18n.PATRON_PATRON_MANAGER_NO_EXTRA_BONUSES));
            bonuses[0].setEnabled(true);
            shownCount = 1;
        }
        for (int index = shownCount; index < MAX_BONUSES; index++) {
            bonuses[index].setEnabled(false);
        }
    }

    private static String plain(String value) {
        return value == null ? "" : TextUtil.getLocalizedText(value).replaceAll("§[0-9a-fk-orxA-FK-ORX]", "").trim();
    }

    private void fade() {
        double progress = Math.max(0, Math.min(1, (System.nanoTime() - appearedAt) / FADE_NANOS));
        setAlpha(1 - Math.pow(1 - progress, 3));
    }

}
