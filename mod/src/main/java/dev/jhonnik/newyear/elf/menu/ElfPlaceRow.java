package dev.jhonnik.newyear.elf.menu;

import dev.jhonnik.newyear.elf.ElfSlotType;
import dev.jhonnik.newyear.elf.ElfStatus;
import dev.jhonnik.newyear.i18n.NewYearI18n;
import dev.jhonnik.newyear.tooltip.NewYearTooltips;
import dev.jhonnik.newyear.ui.NewYearMenuTheme;
import dev.matswuuu.simulator.SimulatorTexture;
import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.xdark.clientapi.resource.ResourceLocation;
import gg.cristalix.enginex.color.palette.ButtonColor;
import gg.cristalix.enginex.color.palette.Palette;
import gg.cristalix.enginex.element.Container;
import gg.cristalix.enginex.element.Image;
import gg.cristalix.enginex.element.Rectangle;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.button.Button;
import gg.cristalix.enginex.element.carved.CarvedRectangle;
import gg.cristalix.enginex.event.element.ButtonLeftActionEvent;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;
import gg.cristalix.enginex.util.TextUtil;

import java.util.Objects;

import static dev.jhonnik.newyear.elf.menu.ElfMenuText.formatNumber;
import static dev.jhonnik.newyear.elf.menu.ElfMenuText.setTextIfChanged;
import static dev.jhonnik.newyear.elf.menu.ElfMenuText.statusColor;
import static dev.jhonnik.newyear.elf.menu.ElfMenuText.statusName;

/**
 * A work place row of the elf menu: the icon (head, lock or plus), "Elf N" or "Place N", the status in its color and
 * the output per cycle.
 */
final class ElfPlaceRow {

    private static final double WIDTH = ElfMenu.PLACE_ROW_WIDTH;
    private static final double HEIGHT = 48;
    private static final V3 ICON_SIZE = new V3(40, 40);
    private static final V3 HEAD_SIZE = new V3(32, 32);

    /**
     * The menu the row belongs to.
     */
    interface Host {

        boolean isSelected(ElfSectionView section, ElfSlotView slot);

        /**
         * A click on the row, while no request is pending.
         */
        void select(ElfSectionView section, ElfSlotView slot);
    }

    private final Button button = new Button()
            .setSize(new V3(WIDTH, HEIGHT))
            .setCarveSize(2);

    private final CarvedRectangle iconFrame = new CarvedRectangle()
            .setSize(ICON_SIZE)
            .setPos(new V3(4, 4))
            .setCarveSize(2)
            .setColor(AbstractMenu.SURFACE_ICON_BACKDROP)
            .setInteractive(false);

    private final Image head = new Image()
            .setSize(HEAD_SIZE)
            .setOriginAndAlign(Relative.CENTER)
            .setInteractive(false)
            .setEnabled(false);

    private final Image lock = new Image(SimulatorTexture.LOCK)
            .setSize(new V3(24, 24))
            .setOriginAndAlign(Relative.CENTER)
            .setInteractive(false)
            .setEnabled(false);

    private final Container plus = new Container()
            .setSize(ICON_SIZE)
            .setInteractive(false)
            .addChild(
                    new Rectangle().setSize(new V3(16, 4)).setPos(new V3(12, 18)).setColor(Palette.WHITE),
                    new Rectangle().setSize(new V3(4, 16)).setPos(new V3(18, 12)).setColor(Palette.WHITE)
            );

    private final CarvedRectangle selection = new CarvedRectangle()
            .setSize(new V3(WIDTH, HEIGHT))
            .setCarveSize(2)
            .setColor(NewYearMenuTheme.TITLE.alpha(0.01))
            .setOutlineColor(NewYearMenuTheme.TITLE)
            .setInteractive(false)
            .setEnabled(false);

    private final Text title = new Text().setPos(new V3(54, 7));

    private final Text subtitle = new Text()
            .setScale(0.85)
            .setPos(new V3(54, 27));

    private final Text output = new Text()
            .setScale(0.85)
            .setColor(NewYearMenuTheme.MUTED)
            .setOrigin(Relative.TOP_RIGHT)
            .setPos(new V3(WIDTH - 10, 7));

    private final Host host;

    private ElfSectionView section;
    private ElfSlotView slot;

    private ButtonColor appliedColor;
    private String appliedTexture;
    private String tooltip = "";

    ElfPlaceRow(Host host) {
        this.host = host;

        iconFrame.addChild(head, lock, plus);
        button.addChild(iconFrame, title, subtitle, output, selection);

        NewYearTooltips.text(button, () -> tooltip);

        button.registerEvent(ButtonLeftActionEvent.class, event -> {
            if (section != null && slot != null && !host.isSelected(section, slot)) {
                host.select(section, slot);
            }
        });
    }

    Button getButton() {
        return button;
    }

    void update(ElfSectionView section, ElfSlotView slot) {
        this.section = section;
        this.slot = slot;

        boolean selected = host.isSelected(section, slot);
        boolean donate = slot.getType() == ElfSlotType.DONATE;
        boolean occupied = slot.isOccupied();
        boolean locked = !occupied && !slot.isAvailable() && !donate;

        ButtonColor color = donate && !occupied
                ? AbstractMenu.FEATURE_BUTTON : selected
                ? NewYearMenuTheme.PRIMARY : NewYearMenuTheme.NEUTRAL;

        if (!Objects.equals(appliedColor, color)) {
            button.setButtonColorInstant(color);
            appliedColor = color;
        }

        selection.setEnabled(selected);

        String texturePath = occupied ? slot.getSlotTexturePath() : null;

        if (!Objects.equals(appliedTexture, texturePath)) {
            ResourceLocation texture = texturePath == null ? null : SimulatorTexture.resolve(texturePath);

            if (texture != null) {
                head.setTexture(texture);
            }

            head.setEnabled(texture != null);
            appliedTexture = texturePath;
        }

        lock.setEnabled(locked);
        plus.setEnabled(!occupied && !locked);

        setTextIfChanged(
                title,
                SimulatorI18n.of(occupied ? NewYearI18n.ELF_ELF_MENU_ELF_PREFIX : NewYearI18n.ELF_ELF_MENU_SLOT_PREFIX, slot.getIndex() + 1)
        );

        ElfStatus shownStatus = slot.isPaused() ? ElfStatus.PAUSED : slot.getStatus();

        setTextIfChanged(
                subtitle,
                occupied
                        ? statusColor(shownStatus) + TextUtil.getLocalizedText(statusName(shownStatus))
                        : donate ? "§d" + TextUtil.getLocalizedText(NewYearI18n.ELF_ELF_MENU_EXTRA_SLOT)
                        : slot.isAvailable() ? "§f" + TextUtil.getLocalizedText(NewYearI18n.COMMON_FREE)
                        : "§7" + TextUtil.getLocalizedText(NewYearI18n.ELF_ELF_MENU_CLOSED)
        );

        setTextIfChanged(
                output,
                occupied ? SimulatorI18n.of(NewYearI18n.ELF_ELF_MENU_PER_CYCLE_SUFFIX, formatNumber(slot.getEfficiency())) : ""
        );

        tooltip = TextUtil.getLocalizedText(SimulatorI18n.of(NewYearI18n.ELF_ELF_MENU_SLOT_TOOLTIP,
                section.getDisplayName(), slot.getIndex() + 1));

        if (donate) {
            tooltip += TextUtil.getLocalizedText(NewYearI18n.ELF_ELF_MENU_SLOT_TOOLTIP_EXTRA);
        }

        if (occupied) {
            tooltip += TextUtil.getLocalizedText(SimulatorI18n.of(NewYearI18n.ELF_ELF_MENU_SLOT_TOOLTIP_STATUS,
                    slot.isPaused() ? NewYearI18n.ELF_ELF_MENU_STATE_PAUSED : statusName(slot.getStatus())));
        } else {
            tooltip += TextUtil.getLocalizedText(slot.isAvailable()
                    ? NewYearI18n.ELF_ELF_MENU_SLOT_TOOLTIP_NOT_HIRED : NewYearI18n.ELF_ELF_MENU_SLOT_TOOLTIP_LOCKED);
        }
    }
}
