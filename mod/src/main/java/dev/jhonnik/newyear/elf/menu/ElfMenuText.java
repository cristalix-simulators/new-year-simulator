package dev.jhonnik.newyear.elf.menu;

import dev.jhonnik.newyear.elf.ElfSection;
import dev.jhonnik.newyear.elf.ElfStatus;
import dev.jhonnik.newyear.elf.ElfUpgradeType;
import dev.jhonnik.newyear.i18n.NewYearI18n;
import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.matswuuu.simulator.number.BigNumber;
import gg.cristalix.enginex.element.Text;

import java.util.Locale;
import java.util.Objects;

/**
 * Names, colors and number formats of the elf menu.
 */
final class ElfMenuText {

    private ElfMenuText() {
    }

    static String shortUpgradeName(ElfUpgradeType type) {
        if (type == null) {
            return NewYearI18n.ELF_ELF_MENU_UPGRADE;
        }

        switch (type) {
            case ENERGY_EFFICIENCY:
                return NewYearI18n.ELF_ELF_MENU_ENERGY_EFFICIENCY;
            case EFFICIENCY:
                return NewYearI18n.ELF_ELF_MENU_EFFICIENCY;
            case SPEED:
                return NewYearI18n.ELF_ELF_MENU_WORK_SPEED;
            case CAPACITY:
                return NewYearI18n.ELF_ELF_MENU_CAPACITY;
            case DELIVERY_SPEED:
                return NewYearI18n.COMMON_DELIVERY;
            default:
                return type.name();
        }
    }

    static String sectionResource(ElfSection section) {
        switch (section) {
            case WOOD:
                return NewYearI18n.COMMON_WOOD;
            case FLOWERS:
                return NewYearI18n.COMMON_FLOWERS;
            case GIFTS:
                return NewYearI18n.COMMON_GIFTS;
            default:
                return section.name();
        }
    }

    static String cargoText(ElfSectionView section, ElfSlotView slot) {
        if (section != null && section.getSection() == ElfSection.GIFTS) {
            return SimulatorI18n.of(NewYearI18n.ELF_ELF_MENU_PACKING_PENDING, formatted(slot.getStoredAmount()));
        }
        return SimulatorI18n.of(NewYearI18n.ELF_ELF_MENU_CARGO, formatted(slot.getStoredAmount()), formatNumber(slot.getCapacity()));
    }

    static String statusName(ElfStatus status) {
        if (status == null) {
            return NewYearI18n.ELF_ELF_MENU_UNKNOWN_LOWER;
        }

        switch (status) {
            case IDLE:
                return NewYearI18n.ELF_ELF_MENU_STATE_READY;
            case WORKING:
                return NewYearI18n.ELF_ELF_MENU_STATE_WORKING;
            case DELIVERING:
                return NewYearI18n.ELF_ELF_MENU_STATE_DELIVERING;
            case WAITING_FOR_MATERIALS:
                return NewYearI18n.ELF_ELF_MENU_STATE_NO_MATERIALS;
            case INVENTORY_FULL:
                return NewYearI18n.ELF_ELF_MENU_STATE_NO_SPACE;
            case WAITING_FOR_ENERGY:
                return NewYearI18n.ELF_ELF_MENU_STATE_WAITING_ENERGY;
            case PAUSED:
                return NewYearI18n.ELF_ELF_MENU_STATE_PAUSED;
            case MOVING_TO_WORK:
                return NewYearI18n.ELF_ELF_MENU_GOING_TO_RESOURCE;
            case MOVING_TO_DELIVERY:
                return NewYearI18n.ELF_ELF_MENU_GOING_TO_DELIVER;
            case UNAVAILABLE:
                return NewYearI18n.ELF_ELF_MENU_UNAVAILABLE;
            default:
                return NewYearI18n.ELF_ELF_MENU_UNKNOWN;
        }
    }

    static String statusColor(ElfStatus status) {
        if (status == null) {
            return "§7";
        }

        switch (status) {
            case WORKING:
                return "§a";
            case DELIVERING:
                return "§b";
            case WAITING_FOR_MATERIALS:
            case INVENTORY_FULL:
            case WAITING_FOR_ENERGY:
                return "§e";
            case PAUSED:
                return "§6";
            case UNAVAILABLE:
                return "§8";
            default:
                return "§f";
        }
    }

    /**
     * Title of the button of a donate product, {@code null} for products the menu has no button for.
     */
    static String donateButtonName(ElfDonateProduct.Role role) {
        if (role == null) {
            return null;
        }
        switch (role) {
            case OFFLINE_WORK:
                return NewYearI18n.ELF_ELF_MENU_OFFLINE_WORK;
            case EXTRA_ENERGY:
                return NewYearI18n.ELF_ELF_MENU_EXTRA_ENERGY;
            case FAST_ENERGY_RECOVERY:
                return NewYearI18n.ELF_ELF_MENU_FAST_REGENERATION;
            default:
                return null;
        }
    }

    static String donateButtonDescription(ElfDonateProduct.Role role) {
        switch (role) {
            case OFFLINE_WORK:
                return NewYearI18n.ELF_ELF_MENU_OFFLINE_WORK_DESCRIPTION;
            case EXTRA_ENERGY:
                return NewYearI18n.ELF_ELF_MENU_EXTRA_ENERGY_DESCRIPTION;
            case FAST_ENERGY_RECOVERY:
                return NewYearI18n.ELF_ELF_MENU_FAST_REGENERATION_DESCRIPTION;
            default:
                return "";
        }
    }

    static String formatUpgradeValue(ElfUpgradeType type, double value) {
        if (type == ElfUpgradeType.SPEED || type == ElfUpgradeType.DELIVERY_SPEED) {
            return SimulatorI18n.of(NewYearI18n.ELF_ELF_MENU_SECONDS, formatNumber(value));
        }

        return formatNumber(value);
    }

    static String formatted(BigNumber value) {
        return value == null ? "0" : value.getFormatted();
    }

    static String formatNumber(double value) {
        long rounded = Math.round(value);

        if (Math.abs(value - rounded) < 0.000001) {
            return String.valueOf(rounded);
        }

        return String.format(Locale.US, "%.1f", value);
    }

    static String formatDuration(long milliseconds) {
        return SimulatorI18n.of(NewYearI18n.ELF_ELF_MENU_SECONDS, formatNumber(milliseconds / 1_000.0));
    }

    static String formatClock(long milliseconds) {
        long totalSeconds = Math.max(0, (milliseconds + 999) / 1_000);

        return String.format(
                Locale.US,
                "%02d:%02d",
                totalSeconds / 60,
                totalSeconds % 60
        );
    }

    static void setTextIfChanged(Text text, String value) {
        if (!Objects.equals(text.getOriginalText(), value)) {
            text.setValue(value);
        }
    }
}
