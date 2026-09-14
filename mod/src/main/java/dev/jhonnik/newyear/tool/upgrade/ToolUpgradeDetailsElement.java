package dev.jhonnik.newyear.tool.upgrade;

import dev.jhonnik.newyear.NewYearChannel;
import dev.jhonnik.newyear.tool.Tool;
import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.element.CompoundDisplay;
import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.matswuuu.simulator.util.NumberUtils;
import dev.matswuuu.simulator.visual.display.item.ItemDisplay;
import dev.xdark.clientapi.item.ItemStack;
import dev.xdark.clientapi.nbt.NBTTagCompound;
import dev.xdark.clientapi.nbt.NBTTagList;
import dev.xdark.clientapi.render.font.Font;
import gg.cristalix.enginex.color.Color;
import gg.cristalix.enginex.color.palette.ButtonColor;
import gg.cristalix.enginex.color.palette.MinecraftColor;
import gg.cristalix.enginex.color.palette.Palette;
import gg.cristalix.enginex.element.Container;
import gg.cristalix.enginex.element.Rectangle;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.button.Button;
import gg.cristalix.enginex.element.carved.CarvedRectangle;
import gg.cristalix.enginex.event.element.ButtonLeftActionEvent;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;

public class ToolUpgradeDetailsElement extends Container {

    public static final V3 SIZE = new V3(460, 590);

    private static final double INSET = 14;

    private static final double CONTENT_WIDTH =
            SIZE.getX() - INSET * 2;

    private final Tool tool;
    private final ToolUpgradeView upgrade;

    public ToolUpgradeDetailsElement(
            Tool tool,
            ToolUpgradeView upgrade
    ) {
        this.tool = tool;
        this.upgrade = upgrade;

        setSize(SIZE);

        CarvedRectangle background = new CarvedRectangle()
                .setSize(SIZE)
                .setCarveSize(2)
                .setColor(AbstractMenu.BACKGROUND_COLOR)
                .setOutlineColor(Palette.BLUE);

        Container resultPreview = createResultPreview();

        Text upgradeName = new Text(upgrade.getDisplayName())
                .setScale(1)
                .setColor(MinecraftColor.MINECRAFT_7)
                .setPos(new V3(0, 274))
                .setOriginAndAlign(Relative.TOP);

        Text valueTransition = new Text(getValueTransition())
                .setScale(1.16)
                .setPos(new V3(0, 308))
                .setOriginAndAlign(Relative.TOP);

        Text levelTransition = new Text(getLevelTransition())
                .setScale(1)
                .setColor(Palette.BLUE_LIGHT)
                .setPos(new V3(0, 344))
                .setOriginAndAlign(Relative.TOP);

        Rectangle separator = new Rectangle()
                .setSize(new V3(CONTENT_WIDTH, 2))
                .setColor(Palette.GRAY_28)
                .setPos(new V3(0, 396))
                .setOriginAndAlign(Relative.TOP);

        Text status = new Text(getStatusText())
                .setScale(1)
                .setColor(getStatusColor())
                .setPos(new V3(0, 426))
                .setOriginAndAlign(Relative.TOP);

        Text hint = new Text(getHintText())
                .setScale(1)
                .setColor(MinecraftColor.MINECRAFT_7)
                .setPos(new V3(0, 458))
                .setOriginAndAlign(Relative.TOP);

        Button upgradeButton = createUpgradeButton();

        background.addChild(
                AbstractMenu.getTitleElement(
                        "После улучшения",
                        CONTENT_WIDTH
                ).setPos(new V3(INSET, INSET)),
                resultPreview,
                upgradeName,
                valueTransition,
                levelTransition,
                separator,
                status,
                hint,
                upgradeButton
        );
        addChild(background);
    }

    private Container createResultPreview() {
        Text toolName = new Text(tool.getDisplayName())
                .setFont(Font.MINECRAFT_FIVE)
                .setScale(1.16)
                .setPos(new V3(0, 0))
                .setOriginAndAlign(Relative.TOP);

        CompoundDisplay toolDisplay = createEnchantedDisplay()
                .setPos(new V3(0, 24))
                .setOriginAndAlign(Relative.TOP);

        Text level = new Text(getResultLevelText())
                .setScale(1)
                .setColor(Palette.BLUE_LIGHT)
                .setPos(new V3(-4, 0))
                .setOriginAndAlign(Relative.TOP_RIGHT);

        return new Container()
                .setSize(new V3(CONTENT_WIDTH, 190))
                .setPos(new V3(0, 54))
                .setOriginAndAlign(Relative.TOP)
                .addChild(
                        toolName,
                        toolDisplay,
                        level
                );
    }

    private CompoundDisplay createEnchantedDisplay() {
        CompoundDisplay display = new CompoundDisplay()
                .setSize(new V3(150, 150));

        if (!(tool.getDisplay() instanceof ItemDisplay)) {
            return display.apply(tool);
        }

        ItemDisplay itemDisplay =
                (ItemDisplay) tool.getDisplay();

        ItemStack source = itemDisplay.getItem();

        if (source == null) {
            return display.apply(tool);
        }

        ItemStack item = source.copy();
        applyEnchantmentGlint(item);

        return display.setItem(item);
    }

    private static void applyEnchantmentGlint(ItemStack item) {
        NBTTagList enchantments = NBTTagList.of();

        NBTTagCompound enchantment = NBTTagCompound.of();
        enchantment.put("id", (short) 0);
        enchantment.put("lvl", (short) 1);

        enchantments.add(enchantment);
        item.setTagInfo("ench", enchantments);
    }

    private Button createUpgradeButton() {
        Button button = new Button(getButtonText())
                .setSize(new V3(CONTENT_WIDTH, 40))
                .setPos(new V3(0, -INSET))
                .setOriginAndAlign(Relative.BOTTOM)
                .setButtonColor(
                        upgrade.isMaximumLevel()
                                ? ButtonColor.GRAY_62
                                : ButtonColor.BLUE
                );

        button.getTextElement().setScale(1);
        button.setActiveInstant(upgrade.isPurchasable());

        button.registerEvent(
                ButtonLeftActionEvent.class,
                event -> {
                    if (!upgrade.isPurchasable()) {
                        return;
                    }

                    button.setActiveInstant(false);
                    button.setText("Улучшаем...");

                    MessageService.get().sendJson(
                            NewYearChannel.BUY_TOOL_UPGRADE,
                            new BuyToolUpgradePayload(
                                    tool.getName(),
                                    upgrade.getId()
                            )
                    );
                }
        );

        return button;
    }

    private String getResultLevelText() {
        if (upgrade.isMaximumLevel()) {
            return "MAX";
        }

        return NumberUtils.toRoman(upgrade.getNextLevel());
    }

    private String getLevelTransition() {
        if (upgrade.isMaximumLevel()) {
            return "Максимальный уровень";
        }

        return formatLevel(upgrade.getCurrentLevel())
                + "  →  "
                + formatLevel(upgrade.getNextLevel());
    }

    private String getValueTransition() {
        if (upgrade.isMaximumLevel()) {
            return upgrade.getCurrentValue();
        }

        return upgrade.getCurrentValue()
                + "  §b→§r  "
                + upgrade.getNextValue();
    }

    private String getStatusText() {
        if (upgrade.isMaximumLevel()) {
            return "Улучшение полностью изучено";
        }

        if (upgrade.isPurchasable()) {
            return "Все требования выполнены";
        }

        return "Выполнены не все требования";
    }

    private String getHintText() {
        if (upgrade.isMaximumLevel()) {
            return "Дальнейшее улучшение недоступно";
        }

        if (upgrade.isPurchasable()) {
            return "Инструмент готов к улучшению";
        }

        return "Проверьте требования в левой панели";
    }

    private Color getStatusColor() {
        return upgrade.isMaximumLevel()
                || upgrade.isPurchasable()
                ? Palette.GREEN
                : Palette.RED;
    }

    private String getButtonText() {
        if (upgrade.isMaximumLevel()) {
            return "Максимальный уровень";
        }

        if (!upgrade.isPurchasable()) {
            return "Недоступно";
        }

        return "Улучшить до "
                + NumberUtils.toRoman(upgrade.getNextLevel());
    }

    private static String formatLevel(int level) {
        return level <= 0
                ? "0"
                : NumberUtils.toRoman(level);
    }
}