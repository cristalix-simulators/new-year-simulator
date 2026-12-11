package dev.jhonnik.newyear.gift.craft.menu;

import dev.jhonnik.newyear.gift.sleigh.SleighOrderKind;
import dev.jhonnik.newyear.gift.sleigh.SleighPayload;
import dev.jhonnik.newyear.i18n.NewYearI18n;
import dev.jhonnik.newyear.tooltip.NewYearTooltips;
import dev.jhonnik.newyear.toy.Toy;
import dev.jhonnik.newyear.toy.ToyCondition;
import dev.jhonnik.newyear.ui.NewYearMenuTheme;
import dev.jhonnik.newyear.wrappingpaper.WrappingPaper;
import dev.matswuuu.simulator.element.CompoundDisplay;
import dev.matswuuu.simulator.element.HasRarityElement;
import dev.matswuuu.simulator.element.block.TitleElement;
import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.matswuuu.simulator.rare.Rarity;
import dev.xdark.clientapi.render.font.Font;
import gg.cristalix.enginex.color.Color;
import gg.cristalix.enginex.color.palette.Palette;
import gg.cristalix.enginex.element.Container;
import gg.cristalix.enginex.element.Rectangle;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.button.Button;
import gg.cristalix.enginex.element.carved.CarvedRectangle;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;
import gg.cristalix.enginex.element.scrollview.type.VerticalScrollView;
import gg.cristalix.enginex.event.element.ButtonLeftActionEvent;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;
import gg.cristalix.enginex.util.TextUtil;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.Predicate;

/**
 * The orders that wait for a gift, shown while the components are chosen, so the player sees what to make. Each order
 * is a card: the gift it asks for in the color of its rarity, under a divider the paper and the toy that make it, and at the
 * top right a green mark once the chosen paper and toy make the gift it asks for. The wishes for the toy are listed
 * under it.
 */
final class GiftCraftOrders {

    private static final double TITLE_HEIGHT = 16;
    /** Inside a card and between any two elements: 8 pixels. */
    private static final double INSET = 16;
    private static final double GAP = 16;
    /** Between the lines of what makes the gift, which belong together, and between a glyph and its text. */
    private static final double PAIR_GAP = 8;
    private static final double DIVIDER = 2;
    private static final double PLATE_PADDING_X = 16;
    private static final double PLATE_PADDING_Y = 8;
    private static final String PAPER_GLYPH = "\uE3E7";
    private static final String TOY_GLYPH = "\uE04B";
    private static final double ICON = 40;
    private static final double MODEL = 34;
    private static final double TEXT_X = INSET + ICON + GAP;
    private static final double LINE = 16;
    /** The bar of a scroll view stands this far right of it; the list leaves the room, so the bar stays inside. */
    private static final double SCROLL_RESERVE = 14;

    private final Container root = new Container();
    private final TitleElement title;
    private final VerticalScrollView<VerticalLayout> list = new VerticalScrollView<>(VerticalLayout.class);
    private final Text empty;
    private final double rowWidth;
    private final List<Row> rows = new ArrayList<>();
    /** The orders opened in full, kept while the list is rebuilt. */
    private final Set<String> expanded = new HashSet<>();
    private List<SleighPayload.OrderView> shown = Collections.emptyList();

    GiftCraftOrders(double width, double height) {
        rowWidth = width - SCROLL_RESERVE;
        root.setSize(new V3(width, height));
        title = GiftCraftMenuElements.sectionTitle(NewYearI18n.GIFT_CRAFT_ORDERS, 0, 0, width);
        double listY = TITLE_HEIGHT + GAP;
        list.setSize(new V3(rowWidth, height - listY));
        list.setPos(new V3(0, listY));
        list.setDisableBarOnInactive(true);
        list.getBar().setColor(NewYearMenuTheme.SCROLL_TRACK);
        list.getHandle().setColor(NewYearMenuTheme.SCROLL_HANDLE);
        list.getLayout().setSpacing(GAP);
        empty = new Text()
                .setAutoSkip(width)
                .setColor(AbstractMenu.TEXT_HOVER)
                .setPos(new V3(0, listY))
                .setInteractive(false);
        empty.setValue(NewYearI18n.GIFT_CRAFT_ORDERS_EMPTY);
        root.addChild(title, list, empty);
    }

    Container getRoot() {
        return root;
    }

    /** Shows the orders the server sent; the rows are rebuilt only when the orders change. */
    void setOrders(List<SleighPayload.OrderView> orders) {
        List<SleighPayload.OrderView> incoming = orders == null ? Collections.emptyList() : orders;
        if (ids(incoming).equals(ids(shown))) {
            return;
        }
        shown = incoming;
        expanded.retainAll(ids(incoming));
        title.setTitle(SimulatorI18n.of(NewYearI18n.GIFT_CRAFT_ORDERS_COUNT, shown.size()));
        list.clearChildren();
        rows.clear();
        for (SleighPayload.OrderView order : shown) {
            Row row = new Row(order);
            rows.add(row);
            list.addChild(row.plate);
        }
        list.setScrollProgress(0);
        empty.setEnabled(shown.isEmpty());
    }

    /**
     * Marks the orders the chosen paper and toy would make the gift for, and in green the extra pay of each wish the
     * chosen toy meets.
     */
    void updateMatches(WrappingPaper paper, Toy toy) {
        for (Row row : rows) {
            row.match.setEnabled(matches(row.order, paper, toy));
            for (Wish wish : row.wishes) {
                wish.bonus.setColor(toy != null && wish.met(toy) ? Palette.GREEN_LIGHT : AbstractMenu.TEXT_HOVER);
            }
        }
    }

    /**
     * The gift is the one the paper makes, of the rarity of the paper, and the toy has the same rarity. A named order
     * asks for one toy as well.
     */
    private static boolean matches(SleighPayload.OrderView order, WrappingPaper paper, Toy toy) {
        if (paper == null || toy == null || paper.getRarity() != order.getRarity()) {
            return false;
        }
        return order.getKind() == SleighOrderKind.NAMED
                ? toy.getName().equals(order.getToyKey())
                : toy.getRarity() == order.getRarity();
    }

    private static List<String> ids(List<SleighPayload.OrderView> orders) {
        List<String> ids = new ArrayList<>(orders.size());
        for (SleighPayload.OrderView order : orders) {
            ids.add(String.valueOf(order.getId()));
        }
        return ids;
    }

    private static String rarityName(Rarity rarity) {
        return rarity == null ? "" : TextUtil.getLocalizedText(rarity.getDisplayName());
    }

    /** The rarity in lower case, to follow a word: any epic toy. */
    private static String lowerRarity(Rarity rarity) {
        return rarityName(rarity).toLowerCase(Locale.ROOT);
    }

    private static Color rarityColor(Rarity rarity) {
        Color color = rarity == null ? null : HasRarityElement.fromRarity(rarity);
        return color == null ? Palette.WHITE : color;
    }

    private final class Row {

        private final SleighPayload.OrderView order;
        private final Button plate;
        private final Text match;
        private final List<Wish> wishes = new ArrayList<>();
        private final Container details = new Container().setInteractive(false);
        private final double collapsedHeight;
        private final double expandedHeight;

        /**
         * A short preview first: the gift, its name centered on its icon, and the toy it needs under the name. A click
         * opens the rest under a divider: the paper and the wishes for the toy, and closes it again. The texts wrap
         * and the card grows to hold them.
         */
        private Row(SleighPayload.OrderView order) {
            this.order = order;
            plate = new Button()
                    .setCarveSize(4)
                    .setButtonColor(NewYearMenuTheme.SELECTABLE);

            Color rarity = rarityColor(order.getRarity());
            CarvedRectangle icon = new CarvedRectangle()
                    .setSize(new V3(ICON, ICON))
                    .setCarveSize(2)
                    .setColor(AbstractMenu.SURFACE_ICON_BACKDROP)
                    .setOutlineColor(rarity)
                    .setInteractive(false);
            CompoundDisplay model = new CompoundDisplay()
                    .setSize(new V3(MODEL, MODEL))
                    .setOriginAndAlign(Relative.CENTER);
            if (order.getGiftModel() != null) {
                model.apply(order.getGiftModel());
            }
            icon.addChild(model);

            match = new Text(NewYearI18n.GIFT_CRAFT_ORDER_MATCH)
                    .setFont(Font.MINECRAFT_FIVE)
                    .setColor(Palette.GREEN_LIGHT)
                    .setInteractive(false)
                    .setEnabled(false);
            // Only the name shares its line with the mark; the toy under it takes the whole width.
            double textWidth = rowWidth - TEXT_X - INSET;
            Text name = text(order.getGiftName(), textWidth - match.getSizeX() - GAP, rarity);
            boolean named = order.getKind() == SleighOrderKind.NAMED;
            Container toyLine = line(TOY_GLYPH, named ? order.getToyName()
                            : SimulatorI18n.of(NewYearI18n.GIFT_CRAFT_ORDER_ANY_TOY, lowerRarity(order.getRarity())),
                    named ? rarityColor(order.getToyRarity()) : rarity, textWidth);
            double nameHeight = Math.max(LINE, name.getSizeY());
            double textHeight = nameHeight + PAIR_GAP + toyLine.getSizeY();
            double headerHeight = Math.max(ICON, textHeight);
            double textTop = INSET + (headerHeight - textHeight) / 2;
            icon.setPos(new V3(INSET, INSET + (headerHeight - ICON) / 2));
            name.setPos(new V3(TEXT_X, textTop));
            toyLine.setPos(new V3(TEXT_X, textTop + nameHeight + PAIR_GAP));
            match.setPos(new V3(rowWidth - INSET - match.getSizeX(), textTop));
            collapsedHeight = even(INSET + headerHeight + INSET);

            // The details: a divider, the paper, then the wishes for the toy, each on a plate of its own across the
            // card, its extra pay centered on its text and green once the chosen toy meets it.
            double width = rowWidth - 2 * INSET;
            Rectangle divider = new Rectangle()
                    .setSize(new V3(width, DIVIDER))
                    .setColor(AbstractMenu.SURFACE_DIVIDER)
                    .setInteractive(false);
            Container paperLine = line(PAPER_GLYPH, SimulatorI18n.of(NewYearI18n.GIFT_CRAFT_ORDER_PAPER,
                    rarityName(order.getRarity())), rarity, width);
            paperLine.setPos(new V3(0, DIVIDER + GAP));
            details.addChild(divider, paperLine);
            double bottom = paperLine.getPos().getY() + paperLine.getSizeY();
            addWishes(order);
            if (!wishes.isEmpty()) {
                TitleElement caption = GiftCraftMenuElements.sectionTitle(NewYearI18n.GIFT_CRAFT_ORDER_TOY_WISHES,
                        0, bottom + GAP, width);
                details.addChild(caption);
                bottom = caption.getPos().getY() + Math.max(LINE, caption.getSizeY());
                for (Wish wish : wishes) {
                    CarvedRectangle wishPlate = wishPlate(wish, width).setPos(new V3(0, bottom + PAIR_GAP));
                    details.addChild(wishPlate);
                    bottom = wishPlate.getPos().getY() + wishPlate.getSizeY();
                }
            }
            details.setSize(new V3(width, bottom)).setPos(new V3(INSET, INSET + headerHeight + GAP));
            expandedHeight = even(details.getPos().getY() + bottom + INSET);

            plate.addChild(icon, name, toyLine, match, details);
            plate.registerEvent(ButtonLeftActionEvent.class, event -> setExpanded(!expanded.contains(key())));
            NewYearTooltips.text(plate, () -> expanded.contains(key())
                    ? NewYearI18n.GIFT_CRAFT_ORDER_COLLAPSE : NewYearI18n.GIFT_CRAFT_ORDER_EXPAND);
            setExpanded(expanded.contains(key()));
        }

        private String key() {
            return String.valueOf(order.getId());
        }

        private void setExpanded(boolean open) {
            if (open) {
                expanded.add(key());
            } else {
                expanded.remove(key());
            }
            details.setEnabled(open);
            plate.setSize(new V3(rowWidth, open ? expandedHeight : collapsedHeight));
        }

        private void addWishes(SleighPayload.OrderView order) {
            String bonus = SimulatorI18n.of(NewYearI18n.SLEIGH_PERCENT, Math.round(order.getStarBonus() * 100));
            Rarity rarity = order.getMinToyRarity();
            if (rarity != null) {
                wishes.add(new Wish(SimulatorI18n.of(NewYearI18n.SLEIGH_WISH_TOY_RARITY, rarity.getColoredDisplayName()),
                        bonus, toy -> toy.getRarity() != null && toy.getRarity().ordinal() >= rarity.ordinal()));
            }
            ToyCondition condition = order.getMinCondition();
            if (condition != null) {
                wishes.add(new Wish(SimulatorI18n.of(NewYearI18n.SLEIGH_WISH_CONDITION,
                        SimulatorI18n.of(NewYearI18n.COMMON_COLORED_NAME, condition.getColor(), condition.getDisplayName())),
                        bonus, toy -> toy.getCondition() != null && toy.getCondition().ordinal() >= condition.ordinal()));
            }
            double weight = order.getMinWeight();
            if (weight > 0) {
                wishes.add(new Wish(SimulatorI18n.of(NewYearI18n.SLEIGH_WISH_WEIGHT,
                        String.format(Locale.ROOT, "%.1f", weight)), bonus, toy -> toy.getWeight() + 1.0E-9 >= weight));
            }
        }
    }

    /** One wish of an order for its toy: what it asks, the extra pay it brings, and whether a toy meets it. */
    private static final class Wish {

        private final String value;
        private final Text bonus;
        private final Predicate<Toy> rule;

        private Wish(String value, String bonus, Predicate<Toy> rule) {
            this.value = value;
            this.bonus = new Text(bonus).setColor(AbstractMenu.TEXT_HOVER).setInteractive(false);
            this.rule = rule;
        }

        private boolean met(Toy toy) {
            return rule.test(toy);
        }
    }

    private static CarvedRectangle wishPlate(Wish wish, double width) {
        double textWidth = width - 2 * PLATE_PADDING_X - wish.bonus.getSizeX() - GAP;
        Text text = text(wish.value, textWidth, Palette.WHITE).setPos(new V3(PLATE_PADDING_X, PLATE_PADDING_Y));
        double textHeight = Math.max(LINE, text.getSizeY());
        double height = even(textHeight + 2 * PLATE_PADDING_Y);
        wish.bonus.setPos(new V3(width - PLATE_PADDING_X - wish.bonus.getSizeX(), (height - LINE) / 2));
        return new CarvedRectangle()
                .setSize(new V3(width, height))
                .setCarveSize(2)
                .setColor(AbstractMenu.SURFACE_ICON_BACKDROP)
                .setInteractive(false)
                .addChild(text, wish.bonus);
    }

    /** How far the text of a line stands from its glyph. */
    private static double glyphIndent() {
        return new Text(TOY_GLYPH).getSizeX() + PAIR_GAP;
    }

    /** A glyph in its own colors, and the text after it, wrapped in the room left. */
    private static Container line(String glyph, String value, Color color, double width) {
        Text icon = new Text(glyph).setColor(Palette.WHITE).setInteractive(false);
        double textX = glyphIndent();
        Text text = text(value, width - textX, color).setPos(new V3(textX, 0));
        return new Container()
                .setSize(new V3(width, even(Math.max(Math.max(LINE, icon.getSizeY()), text.getSizeY()))))
                .setInteractive(false)
                .addChild(icon, text);
    }

    private static Text text(String value, double width, Color color) {
        Text text = new Text()
                .setAutoSkip(width)
                .setColor(color)
                .setInteractive(false);
        text.setValue(value);
        return text;
    }

    private static double even(double value) {
        return Math.ceil(value / 2) * 2;
    }
}
