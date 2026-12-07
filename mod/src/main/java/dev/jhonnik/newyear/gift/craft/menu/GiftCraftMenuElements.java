package dev.jhonnik.newyear.gift.craft.menu;

import dev.jhonnik.newyear.i18n.NewYearI18n;
import dev.jhonnik.newyear.gift.craft.*;
import dev.jhonnik.newyear.ui.NewYearMenuTheme;
import dev.jhonnik.newyear.wrappingpaper.WrappingPaper;
import dev.matswuuu.simulator.element.block.TitleElement;
import dev.matswuuu.simulator.element.menu.AbstractMenu;
import gg.cristalix.enginex.element.*;
import gg.cristalix.enginex.element.carved.CarvedRectangle;
import gg.cristalix.enginex.math.V3;
import gg.cristalix.enginex.util.TextUtil;

import java.util.*;

/**
 * Element factories and text helpers of the gift craft menu.
 */
final class GiftCraftMenuElements {

    private GiftCraftMenuElements() {
    }

    static CarvedRectangle panel(Container column) {
        return new CarvedRectangle()
                .setSize(column.getSize())
                .setColor(NewYearMenuTheme.PANEL)
                .setOutlineColor(NewYearMenuTheme.BORDER);
    }

    static TitleElement sectionTitle(String title, double x, double y,
                                             double width) {
        TitleElement heading = AbstractMenu.getTitleElement(title, width);
        heading.setPos(new V3(x, y));
        heading
                .getText()
                .setColor(NewYearMenuTheme.TITLE);
        return heading;
    }

    static String paperName(WrappingPaper paper) {
        return TextUtil.getLocalizedText(paper.getDisplayName())
                .replace(TextUtil.getLocalizedText(NewYearI18n.GIFT_GIFT_CRAFT_MENU_WRAPPING_PAPER_LOWER),
                        TextUtil.getLocalizedText(NewYearI18n.COMMON_PAPER_LOWER));
    }

    static void setWrapped(Text text, String value, double width,
                                   int maxLines) {
        int fontWidth = (int) (width / (2 * text
                .getScale()
                .getX()));
        List<String> lines = TextUtil.wrapMessageIntoLines(TextUtil.getLocalizedText(value), fontWidth);
        if (lines.size() > maxLines) {
            lines = new ArrayList<>(lines.subList(0, maxLines));
            int last = maxLines - 1;
            lines.set(last, TextUtil.truncateMessage(lines.get(last) + "...", fontWidth, false));
        }
        text.setValue(String.join("\n", lines));
    }

    static long now() {
        return System.nanoTime() / 1_000_000;
    }
}
