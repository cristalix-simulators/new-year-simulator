package dev.jhonnik.newyear.gift.upgrade;

import gg.cristalix.enginex.util.TextUtil;
import dev.jhonnik.newyear.gift.Gift;
import dev.jhonnik.newyear.ui.NewYearMenuTheme;
import gg.cristalix.enginex.color.Color;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.button.Button;
import gg.cristalix.enginex.element.carved.CarvedRectangle;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;

/**
 * Element factories, number formats and the local price preview of the gift upgrade menu.
 */
final class GiftUpgradeMenuElements {

    private GiftUpgradeMenuElements() {
    }

    static double clampPercent(double percent) {
        if (!Double.isFinite(percent)) {
            return 50.0;
        }

        double limited = Math.max(GiftUpgradeMath.MIN_PERCENT, Math.min(GiftUpgradeMath.MAX_PERCENT, percent));

        return Math.round(limited * 100.0) / 100.0;
    }

    static String formatPercent(double percent) {
        return BigDecimal.valueOf(percent)
                .setScale(2, RoundingMode.HALF_UP)
                .stripTrailingZeros()
                .toPlainString();
    }

    static String formatMultiplier(double percent) {
        return formatPercent(GiftUpgradeMath.priceMultiplier(percent));
    }

    static Gift createLocalPreview(Gift source, double percent) {
        if (source == null || source.getPrice() == null) {
            return null;
        }
        Gift preview = new Gift();
        preview.setId(source.getId());
        preview.setName(source.getName());
        preview.setDisplayName(source.getDisplayName());
        preview.setDescription(source.getDescription());
        preview.setDisplay(source.getDisplay());
        preview.setRarity(source.getRarity());
        preview.setPrice(source.getPrice().multiply(GiftUpgradeMath.priceMultiplier(percent)));
        preview.setPriceBonus(source.getPriceBonus());
        preview.setLevel(source.getLevel());
        preview.setToyCondition(source.getToyCondition());
        preview.setToyWeight(source.getToyWeight());
        return preview;
    }

    static Color chanceColor(double progress) {
        double value = Math.max(0, Math.min(1, progress));

        if (value <= 0.5) {
            return GiftUpgradeMenu.CHANCE_RED.lerpRGB(GiftUpgradeMenu.CHANCE_YELLOW, value * 2);
        }

        return GiftUpgradeMenu.CHANCE_YELLOW.lerpRGB(GiftUpgradeMenu.CHANCE_GREEN, (value - 0.5) * 2);
    }

    static void fitText(Text text, String value, double maxWidth, double preferredScale) {
        String singleLine = value == null ? "" : TextUtil.getLocalizedText(value).replace('\n', ' ').replace('\r', ' ');
        text.setScale(1);
        text.setValue(singleLine);
        double width = text.getSize().getX();
        double scale = width <= 0 ? preferredScale : Math.min(preferredScale, maxWidth / width);
        text.setScale(scale);
    }

    static double normalize(double angle) {
        return (angle % 360 + 360) % 360;
    }

    static Text text(String value, double x, double y) {
        return new Text(value).setOrigin(Relative.CENTER).setPos(new V3(x, y));
    }

    static Button button(String value, double width, double height) {
        return new Button().setText(value).setSize(new V3(width, height)).setButtonColor(NewYearMenuTheme.NEUTRAL);
    }

    static CarvedRectangle panel(double width, double height) {
        return new CarvedRectangle().setSize(new V3(width, height))
                .setColor(NewYearMenuTheme.PANEL)
                .setOutlineColor(NewYearMenuTheme.BORDER)
                .setCarveSize(4);
    }
}
