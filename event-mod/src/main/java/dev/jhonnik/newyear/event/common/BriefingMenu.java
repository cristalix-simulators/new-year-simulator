package dev.jhonnik.newyear.event.common;

import dev.jhonnik.newyear.event.arena.ArenaPayload;
import dev.jhonnik.newyear.i18n.NewYearI18n;
import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.xdark.clientapi.gui.Screen;
import gg.cristalix.enginex.element.Container;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.carved.CarvedRectangle;
import gg.cristalix.enginex.element.layout.type.HorizontalLayout;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;
import gg.cristalix.enginex.element.scrollview.type.VerticalScrollView;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;
import org.lwjgl.input.Keyboard;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * The briefing before a game: what to do, how to play, the keys, who takes part and when it starts. The player closes
 * it with a key that is shown in it, it goes away by itself when the countdown is over.
 */
final class BriefingMenu extends AbstractMenu {

    private static final double LEFT_WIDTH = 560;
    private static final double RIGHT_WIDTH = 280;
    private static final double WIDTH = LEFT_WIDTH + ArenaElements.GAP + RIGHT_WIDTH;
    private static final double INSET = ArenaElements.INSET;
    private static final double CONTENT_WIDTH = LEFT_WIDTH - INSET * 2;
    private static final double HEADER_HEIGHT = 76;
    private static final double TITLE_Y = 12;
    private static final double GOAL_GAP = 6;
    private static final double TITLE_SCALE = 2;
    private static final double MIN_BODY_HEIGHT = 300;
    private static final double BADGE = 24;
    private static final double RULE_TEXT_X = BADGE + ArenaElements.GAP;
    private static final double RULE_HEIGHT = 28;
    private static final double CONTROL_HEIGHT = 34;
    private static final double MIN_KEYS_WIDTH = 140;
    private static final double SECTION_HEIGHT = 22;
    private static final double PLAYER_HEIGHT = 26;
    private static final double SCROLL_SPACE = 14;
    private static final double PLAYERS_WIDTH = RIGHT_WIDTH - INSET * 2;
    private static final double PLAYERS_Y = INSET + SECTION_HEIGHT + ArenaElements.ROW_GAP;

    private final Text title = ArenaElements.caption()
            .setScale(TITLE_SCALE)
            .setOriginAndAlign(Relative.TOP)
            .setPos(new V3(0, TITLE_Y));
    private final Text goal = new Text()
            .setColor(TEXT_HOVER)
            .setOriginAndAlign(Relative.TOP);
    private final CarvedRectangle header = ArenaElements.plate(WIDTH, HEADER_HEIGHT, ArenaElements.CARVE, SURFACE_DIM);
    private final VerticalLayout content = new VerticalLayout()
            .setInset(INSET)
            .setSpacing(ArenaElements.ROW_GAP)
            .setChildOrigin(Relative.TOP_LEFT);
    private final CarvedRectangle guideCard =
            ArenaElements.plate(LEFT_WIDTH, MIN_BODY_HEIGHT, ArenaElements.CARVE, SURFACE_DIM);
    private final CarvedRectangle playersCard =
            ArenaElements.plate(RIGHT_WIDTH, MIN_BODY_HEIGHT, ArenaElements.CARVE, SURFACE_DIM);
    private final Text playersTitle = ArenaElements.caption()
            .setPos(new V3(INSET, INSET));
    private final VerticalScrollView<VerticalLayout> players = new VerticalScrollView<>(VerticalLayout.class);
    private final CountdownBar timer = new CountdownBar(WIDTH);
    private final Text closeLabel = new Text()
            .setColor(TEXT_HOVER);

    private boolean closedByPlayer;

    private ArenaPayload.Guide guide;
    private List<String> names = new ArrayList<>();

    BriefingMenu() {
        setPlayerCloseDisabled(true);

        header.addChild(title, goal);
        players.setPos(new V3(INSET, PLAYERS_Y));
        players.getLayout().setSpacing(ArenaElements.ROW_GAP);
        players.getBar().setColor(SCROLL_BAR);
        players.getHandle().setColor(SCROLL_HANDLE);
        playersCard.addChild(playersTitle, players);
        guideCard.addChild(content);

        HorizontalLayout body = new HorizontalLayout()
                .setSpacing(ArenaElements.GAP)
                .setChildOrigin(Relative.TOP);
        body.addChild(guideCard, playersCard);

        VerticalLayout window = new VerticalLayout()
                .setInset(INSET)
                .setSpacing(ArenaElements.GAP);
        window.setCarveSize(ArenaElements.WINDOW_CARVE);
        window.setColor(BACKGROUND_COLOR);
        Container foot = new Container()
                .setSize(new V3(WIDTH, ArenaElements.KEY_HEIGHT));
        foot.addChild(ArenaElements.keyHint(Keyboard.KEY_TAB, closeLabel).setOriginAndAlign(Relative.CENTER));
        window.addChild(header, body, timer.getElement(), foot);
        getRootElement().addChild(window);
    }

    /**
     * The player closes the briefing with the key shown in it, which cannot be changed. Escape does not close it.
     */
    @Override
    public void keyTyped(Screen screen, char typed, int code) {
        if (code == Keyboard.KEY_TAB) {
            closedByPlayer = true;
            close();
            return;
        }
        super.keyTyped(screen, typed, code);
    }

    boolean isClosedByPlayer() {
        return closedByPlayer;
    }

    /**
     * The briefing is open again or over: what the player closed is forgotten.
     */
    void forgetClosed() {
        closedByPlayer = false;
    }

    void render(ArenaPayload.Briefing briefing) {
        if (!Objects.equals(guide, briefing.getGuide())) {
            guide = briefing.getGuide();
            renderGuide();
            renderPlayers();
        }
        if (!names.equals(briefing.getPlayers())) {
            names = new ArrayList<>(briefing.getPlayers());
            renderPlayers();
        }
        playersTitle.setValue(ArenaElements.localize(SimulatorI18n.of(NewYearI18n.ARENA_BRIEFING_PLAYERS,
                names.size(), briefing.getExpected())));
    }

    /**
     * @param waiting whether players are still on their way
     */
    void renderTimer(boolean waiting, long millisLeft, long millisTotal) {
        closeLabel.setValue(ArenaElements.localize(NewYearI18n.ARENA_BRIEFING_CLOSE));
        timer.render(timerText(waiting, millisLeft), millisTotal <= 0 ? 0 : millisLeft / (double) millisTotal);
    }

    /**
     * The words about the time, already translated.
     */
    static String timerText(boolean waiting, long millisLeft) {
        return ArenaElements.localize(SimulatorI18n.of(waiting
                        ? NewYearI18n.ARENA_BRIEFING_WAITING : NewYearI18n.ARENA_BRIEFING_COUNTDOWN,
                (millisLeft + 999) / 1000));
    }

    private void renderGuide() {
        title.setColor(ACCENT_HOVER);
        renderHeader();
        playersTitle.setColor(ACCENT_HOVER);

        content.clearChildren();
        content.addChild(section(NewYearI18n.ARENA_BRIEFING_RULES, 0));
        for (int index = 0; index < guide.getRules().size(); index++) {
            content.addChild(rule(index + 1, guide.getRules().get(index)));
        }
        content.addChild(section(NewYearI18n.ARENA_BRIEFING_CONTROLS, ArenaElements.GAP));
        List<HorizontalLayout> keys = new ArrayList<>();
        double keysWidth = MIN_KEYS_WIDTH;
        for (ArenaPayload.Control control : guide.getControls()) {
            HorizontalLayout layout = ArenaElements.keys(control)
                    .setOriginAndAlign(Relative.LEFT)
                    .setPos(new V3(ArenaElements.GAP, 0));
            keys.add(layout);
            keysWidth = Math.max(keysWidth, ArenaElements.even(layout.getSizeX() + ArenaElements.GAP * 3));
        }
        for (int index = 0; index < keys.size(); index++) {
            content.addChild(control(guide.getControls().get(index), keys.get(index), keysWidth));
        }

        double height = Math.max(MIN_BODY_HEIGHT, ArenaElements.even(content.getSizeY()));
        guideCard.setSize(new V3(LEFT_WIDTH, height));
        playersCard.setSize(new V3(RIGHT_WIDTH, height));
        players.setSize(new V3(PLAYERS_WIDTH, height - PLAYERS_Y - INSET));
    }

    private void renderHeader() {
        double room = WIDTH - INSET * 2;
        ArenaElements.fit(title, ArenaElements.localize(guide.getTitle()), room / TITLE_SCALE);
        ArenaElements.fit(goal, ArenaElements.localize(guide.getGoal()), room);
        double goalY = TITLE_Y + ArenaElements.even(title.getSizeY() * TITLE_SCALE) + GOAL_GAP;
        goal.setPos(new V3(0, goalY));
        header.setSize(new V3(WIDTH, Math.max(HEADER_HEIGHT, ArenaElements.even(goalY + goal.getSizeY() + TITLE_Y))));
    }

    /**
     * @param space the room above the caption, to set it apart from what is over it
     */
    private Container section(String key, double space) {
        Text text = ArenaElements.caption()
                .setColor(ACCENT_HOVER)
                .setOriginAndAlign(Relative.BOTTOM_LEFT);
        text.setValue(ArenaElements.localize(key));
        return new Container()
                .setSize(new V3(CONTENT_WIDTH, SECTION_HEIGHT + space))
                .addChild(text);
    }

    private Container rule(int number, String value) {
        Text text = new Text()
                .setAutoSkip(CONTENT_WIDTH - RULE_TEXT_X)
                .setOriginAndAlign(Relative.LEFT)
                .setPos(new V3(RULE_TEXT_X, 0));
        text.setValue(ArenaElements.localize(value));
        Text index = ArenaElements.caption()
                .setColor(ACCENT_HOVER)
                .setOriginAndAlign(Relative.CENTER);
        index.setValue(Integer.toString(number));
        CarvedRectangle badge = ArenaElements.plate(BADGE, BADGE, ArenaElements.SMALL_CARVE, SURFACE_DIVIDER);
        badge.setOriginAndAlign(Relative.LEFT);
        badge.addChild(index);
        return new Container()
                .setSize(new V3(CONTENT_WIDTH, Math.max(RULE_HEIGHT, ArenaElements.even(text.getSizeY() + ArenaElements.ROW_GAP))))
                .addChild(badge, text);
    }

    private static CarvedRectangle control(ArenaPayload.Control control, HorizontalLayout keys, double keysWidth) {
        Text text = new Text()
                .setAutoSkip(CONTENT_WIDTH - keysWidth - ArenaElements.GAP)
                .setColor(TEXT_HOVER)
                .setOriginAndAlign(Relative.LEFT)
                .setPos(new V3(keysWidth, 0));
        text.setValue(ArenaElements.localize(control.getText()));
        CarvedRectangle row = ArenaElements.plate(CONTENT_WIDTH,
                Math.max(CONTROL_HEIGHT, ArenaElements.even(text.getSizeY() + ArenaElements.GAP)),
                ArenaElements.SMALL_CARVE, SURFACE_DIVIDER);
        row.addChild(keys, text);
        return row;
    }

    private void renderPlayers() {
        double progress = players.getScrollProgress();
        players.clearChildren();
        for (String name : names) {
            Text text = new Text()
                    .setOriginAndAlign(Relative.LEFT)
                    .setPos(new V3(ArenaElements.GAP, 0));
            text.setValue(name);
            CarvedRectangle row = ArenaElements.plate(PLAYERS_WIDTH - SCROLL_SPACE, PLAYER_HEIGHT,
                    ArenaElements.SMALL_CARVE, SURFACE_DIVIDER);
            row.addChild(text);
            players.addChild(row);
        }
        players.setScrollProgress(progress);
    }

}
