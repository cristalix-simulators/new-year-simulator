package dev.jhonnik.newyear.event.common;

import dev.jhonnik.newyear.event.arena.ArenaPayload;
import dev.jhonnik.newyear.i18n.NewYearI18n;
import dev.matswuuu.simulator.element.block.TitleElement;
import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.xdark.clientapi.gui.Screen;
import dev.xdark.clientapi.network.NetworkPlayerInfo;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.element.AbstractElement;
import gg.cristalix.enginex.element.Container;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.layout.type.HorizontalLayout;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;
import gg.cristalix.enginex.element.player.PlayerHead;
import gg.cristalix.enginex.element.scrollview.type.VerticalScrollView;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;
import gg.cristalix.enginex.util.TextUtil;
import org.lwjgl.input.Keyboard;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * The briefing before a game, each part on a card of its own: the name and the goal at the top, how to play and the
 * keys on the left, who takes part at the right, and when it starts at the bottom. The player closes it with a key that
 * is shown in it, it goes away by itself when the countdown is over.
 */
final class BriefingMenu extends AbstractMenu {

    private static final double PADDING = 14;
    private static final double GUIDE_WIDTH = 580;
    private static final double PLAYERS_WIDTH = 280;
    /**
     * The inside of the cards that are as wide as the whole briefing.
     */
    private static final double WIDTH = GUIDE_WIDTH + PLAYERS_WIDTH + PADDING * 2 + ArenaElements.GAP;
    private static final double MIN_BODY_HEIGHT = 200;
    private static final double PLAYER_GAP = 8;
    private static final double TITLE_SCALE = 2;
    private static final double GOAL_GAP = 6;
    private static final double LINE = 16;
    private static final double LINE_GAP = 8;
    private static final double RULE_GAP = 18;
    private static final double SECTION_GAP = 24;
    private static final double NUMBER_GAP = 8;
    private static final double PLAYER_HEIGHT = 24;
    private static final double NAME_X = PLAYER_HEIGHT + PLAYER_GAP;
    /**
     * The scroll bar is drawn 10 to the right of the list and is 4 wide: the list gives up 14 for it.
     */
    private static final double SCROLL_SPACE = 14;

    private final Text title = ArenaElements.caption()
            .setScale(TITLE_SCALE)
            .setOriginAndAlign(Relative.TOP);
    private final Text goal = new Text()
            .setColor(TEXT_HOVER)
            .setOriginAndAlign(Relative.TOP);
    private final Container header = new Container();
    private final ArenaPlate headerCard = card(header);
    private final VerticalLayout rulesSection = section(LINE_GAP);
    private final VerticalLayout controlsSection = section(LINE_GAP);
    private final VerticalLayout guideColumn = section(SECTION_GAP);
    private final ArenaPlate guideCard = card(guideColumn);
    private final VerticalLayout playersColumn = section(LINE_GAP);
    private final ArenaPlate playersCard = card(playersColumn);
    private final TitleElement playersTitle = getTitleElement("", PLAYERS_WIDTH);
    private final VerticalScrollView<VerticalLayout> players = new VerticalScrollView<>(VerticalLayout.class);
    private final CountdownBar timer = new CountdownBar(WIDTH);
    private final Text closeLabel = new Text()
            .setColor(TEXT_HOVER);
    private final VerticalLayout bottom = new VerticalLayout()
            .setSpacing(ArenaElements.GAP);
    private final ArenaPlate bottomCard = card(bottom);

    private boolean closedByPlayer;

    private ArenaPayload.Guide guide;
    private List<ArenaPayload.Participant> participants = new ArrayList<>();

    BriefingMenu() {
        setPlayerCloseDisabled(true);

        header.addChild(title, goal);
        players.getLayout().setSpacing(PLAYER_GAP);
        players.getBar().setColor(SCROLL_BAR);
        players.getHandle().setColor(SCROLL_HANDLE);
        playersColumn.addChild(playersTitle, players);
        guideColumn.addChild(rulesSection, controlsSection);
        // The players are a card of their own at the right, as high as the rules and the keys next to them.
        HorizontalLayout body = new HorizontalLayout()
                .setSpacing(ArenaElements.GAP)
                .setChildOrigin(Relative.TOP);
        body.addChild(guideCard, playersCard);

        Container foot = new Container()
                .setSize(new V3(WIDTH, ArenaElements.KEY_HEIGHT));
        foot.addChild(ArenaElements.keyHint(Keyboard.KEY_TAB, closeLabel).setOriginAndAlign(Relative.CENTER));
        bottom.addChild(timer.getElement(), foot);

        VerticalLayout cards = new VerticalLayout()
                .setSpacing(ArenaElements.GAP);
        cards.addChild(headerCard, body, bottomCard);
        renderPlayers();
        getRootElement().addChild(cards);
    }

    private static ArenaPlate card(AbstractElement<?> content) {
        ArenaPlate card = new ArenaPlate(ArenaTexture.PLATE, 0, 0);
        content.setPos(new V3(PADDING, PADDING));
        card.addChild(content);
        return card;
    }

    /**
     * The cards take the size of what is in them; the two in the middle are as high as each other.
     */
    private void fitCards(double bodyHeight) {
        resize(headerCard, WIDTH, header.getSizeY());
        resize(guideCard, GUIDE_WIDTH, bodyHeight);
        resize(playersCard, PLAYERS_WIDTH, bodyHeight);
        resize(bottomCard, WIDTH, ArenaElements.even(bottom.getSizeY()));
    }

    private static void resize(ArenaPlate card, double width, double height) {
        double sizeX = width + PADDING * 2;
        double sizeY = height + PADDING * 2;
        if (card.getSizeX() != sizeX || card.getSizeY() != sizeY) {
            card.setSize(new V3(sizeX, sizeY));
        }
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
        boolean guideChanged = !Objects.equals(guide, briefing.getGuide());
        if (guideChanged) {
            guide = briefing.getGuide();
            renderHeader();
            renderGuide();
        }
        boolean playersChanged = !participants.equals(briefing.getPlayers());
        if (playersChanged) {
            participants = new ArrayList<>(briefing.getPlayers());
        }
        if (guideChanged || playersChanged) {
            renderPlayers();
        }
        playersTitle.setTitle(SimulatorI18n.of(NewYearI18n.ARENA_BRIEFING_PLAYERS,
                participants.size(), briefing.getExpected()));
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

    private void renderHeader() {
        title.setColor(ACCENT_HOVER);
        ArenaElements.fit(title, ArenaElements.localize(guide.getTitle()), WIDTH / TITLE_SCALE);
        ArenaElements.fit(goal, ArenaElements.localize(guide.getGoal()), WIDTH);
        double goalY = ArenaElements.even(title.getSizeY() * TITLE_SCALE) + GOAL_GAP;
        goal.setPos(new V3(0, goalY));
        header.setSize(new V3(WIDTH, ArenaElements.even(goalY + goal.getSizeY())));
    }

    private void renderGuide() {
        List<Text> numbers = new ArrayList<>();
        double textX = 0;
        for (int index = 0; index < guide.getRules().size(); index++) {
            Text number = new Text()
                    .setColor(ACCENT_HOVER);
            number.setValue(index + 1 + ".");
            numbers.add(number);
            textX = Math.max(textX, ArenaElements.even(number.getSizeX() + NUMBER_GAP));
        }
        VerticalLayout rules = section(RULE_GAP);
        for (int index = 0; index < numbers.size(); index++) {
            rules.addChild(rule(numbers.get(index), textX, guide.getRules().get(index)));
        }
        rulesSection.clearChildren();
        rulesSection.addChild(getTitleElement(NewYearI18n.ARENA_BRIEFING_RULES, GUIDE_WIDTH), rules);

        controlsSection.clearChildren();
        controlsSection.addChild(getTitleElement(NewYearI18n.ARENA_BRIEFING_CONTROLS, GUIDE_WIDTH));
        for (ArenaPayload.Control control : guide.getControls()) {
            controlsSection.addChild(ArenaElements.control(control, GUIDE_WIDTH));
        }
    }

    /**
     * @param textX where the words start, the width of the column of numbers
     */
    private static Container rule(Text number, double textX, String value) {
        Text text = new Text()
                .setAutoSkip(GUIDE_WIDTH - textX)
                .setPos(new V3(textX, 0));
        text.setValue(ArenaElements.localize(value));
        return new Container()
                .setSize(new V3(GUIDE_WIDTH, Math.max(LINE, ArenaElements.even(text.getSizeY()))))
                .addChild(number, text);
    }

    /**
     * The column of the players takes the height of the rules and the keys; a list longer than that scrolls.
     */
    private void renderPlayers() {
        double height = Math.max(MIN_BODY_HEIGHT, ArenaElements.even(guideColumn.getSizeY()));
        double listHeight = height - LINE - LINE_GAP;
        double needed = participants.size() * (PLAYER_HEIGHT + PLAYER_GAP) - PLAYER_GAP;
        boolean scrolled = needed > listHeight;
        double width = scrolled ? PLAYERS_WIDTH - SCROLL_SPACE : PLAYERS_WIDTH;

        double progress = players.getScrollProgress();
        players.clearChildren();
        for (ArenaPayload.Participant participant : participants) {
            players.addChild(player(participant, width));
        }
        players.setSize(new V3(width, listHeight));
        players.getBar().setEnabled(scrolled);
        players.setScrollProgress(progress);
        fitCards(height);
    }

    /**
     * The head of the player and the name next to it, with no plate: the list only shows who is here. The head is found
     * by the id among the players the client knows.
     */
    private static Container player(ArenaPayload.Participant participant, double width) {
        Container line = new Container()
                .setSize(new V3(width, PLAYER_HEIGHT));
        NetworkPlayerInfo info = Enginex.getClientConnection().getPlayerInfo(participant.getId());
        if (info != null) {
            line.addChild(new PlayerHead(info.getGameProfile())
                    .setSize(new V3(PLAYER_HEIGHT, PLAYER_HEIGHT)));
        }
        // The text of the game is truncated in its own pixels, two units each.
        Text name = new Text()
                .setOriginAndAlign(Relative.LEFT)
                .setPos(new V3(NAME_X, 0));
        name.setValue(TextUtil.truncateMessage(participant.getName(), (int) ((width - NAME_X) / 2), false));
        line.addChild(name);
        return line;
    }

    private static VerticalLayout section(double spacing) {
        return new VerticalLayout()
                .setSpacing(spacing)
                .setChildOrigin(Relative.TOP_LEFT);
    }

}
