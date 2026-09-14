package dev.jhonnik.newyear.tool.upgrade;

import dev.jhonnik.newyear.tool.Tool;
import dev.matswuuu.simulator.element.CompoundDisplay;
import dev.matswuuu.simulator.element.ResourceLayout;
import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.matswuuu.simulator.visual.display.item.ItemDisplay;
import dev.xdark.clientapi.item.ItemStack;
import dev.xdark.clientapi.nbt.NBTTagCompound;
import dev.xdark.clientapi.render.font.Font;
import gg.cristalix.enginex.color.palette.MinecraftColor;
import gg.cristalix.enginex.color.palette.Palette;
import gg.cristalix.enginex.element.Container;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.carved.CarvedRectangle;
import gg.cristalix.enginex.element.layout.type.HorizontalLayout;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;
import gg.cristalix.enginex.element.scrollview.type.VerticalScrollView;
import gg.cristalix.enginex.event.element.ButtonLeftActionEvent;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;
import lombok.Getter;

import java.util.Collections;
import java.util.Objects;

public class ToolUpgradeMenu extends AbstractMenu {

    private static final V3 PANEL_SIZE = new V3(460, 590);
    private static final double CONTENT_WIDTH = 432;

    private static final V3 UPGRADES_SCROLL_SIZE =
            new V3(CONTENT_WIDTH, 104);

    private static final V3 REQUIREMENTS_SCROLL_SIZE =
            new V3(CONTENT_WIDTH, 180);

    private final ResourceLayout balanceLayout;

    private final CompoundDisplay currentToolDisplay;
    private final Text currentToolName;
    private final Text currentUpgradeValue;

    private final VerticalScrollView<VerticalLayout> upgradesScroll;
    private final VerticalScrollView<VerticalLayout> requirementsScroll;

    private final Container resultWrapper;

    private ToolUpgradeMenuPayload payload;

    @Getter
    private ToolUpgradeOptionElement selectedElement;

    public ToolUpgradeMenu() {
        this.balanceLayout = new ResourceLayout();

        this.currentToolName = new Text()
                .setFont(Font.MINECRAFT_FIVE)
                .setScale(1.16)
                .setPos(new V3(0, 0))
                .setOriginAndAlign(Relative.TOP);

        this.currentToolDisplay = new CompoundDisplay()
                .setSize(new V3(150, 150))
                .setPos(new V3(0, 24))
                .setOriginAndAlign(Relative.TOP);

        this.currentUpgradeValue =
                new Text("Выберите улучшение")
                        .setScale(1)
                        .setColor(MinecraftColor.MINECRAFT_7)
                        .setPos(new V3(0, -2))
                        .setOriginAndAlign(Relative.BOTTOM);

        Container currentToolPreview = new Container()
                .setSize(new V3(CONTENT_WIDTH, 182))
                .addChild(
                        currentToolName,
                        currentToolDisplay,
                        currentUpgradeValue
                );

        this.upgradesScroll =
                new VerticalScrollView<>(VerticalLayout.class)
                        .setSize(UPGRADES_SCROLL_SIZE);

        upgradesScroll.getLayout().setSpacing(6);
        configureScroll(upgradesScroll);

        this.requirementsScroll =
                new VerticalScrollView<>(VerticalLayout.class)
                        .setSize(REQUIREMENTS_SCROLL_SIZE);

        requirementsScroll.getLayout().setSpacing(10);
        configureScroll(requirementsScroll);

        VerticalLayout leftContent = new VerticalLayout()
                .setSpacing(10)
                .setPos(new V3(14, 14))
                .addChild(
                        getTitleElement(
                                "Текущий инструмент",
                                CONTENT_WIDTH
                        ),

                        currentToolPreview,

                        getTitleElement(
                                "Доступные улучшения",
                                CONTENT_WIDTH
                        ),

                        upgradesScroll,

                        getTitleElement(
                                "Требования",
                                CONTENT_WIDTH
                        ),

                        requirementsScroll
                );

        CarvedRectangle leftBlock = new CarvedRectangle()
                .setSize(PANEL_SIZE)
                .setCarveSize(2)
                .setColor(BACKGROUND_COLOR)
                .setOutlineColor(
                        Palette.getOutlineColor(BACKGROUND_COLOR)
                )
                .addChild(leftContent);

        this.resultWrapper = new Container()
                .setSize(ToolUpgradeDetailsElement.SIZE);

        HorizontalLayout mainLayout = new HorizontalLayout()
                .setSpacing(14)
                .addChild(
                        leftBlock,
                        resultWrapper
                );

        getRootElement().addChild(mainLayout);

        setHeader("Улучшение инструментов");

        balanceLayout
                .setPos(new V3(-14, 0))
                .setOriginAndAlign(Relative.RIGHT);

        header.getBackgroundCarved().addChild(balanceLayout);

        setFooter(Collections.singletonList(
                "Выберите улучшение слева, чтобы увидеть результат"
        ));
    }

    private static void configureScroll(
            VerticalScrollView<VerticalLayout> scroll
    ) {
        scroll.getBar().setColor(Palette.GREY_DARK_62);
        scroll.getHandle().setColor(Palette.GREY_62);
    }

    public void setPayload(ToolUpgradeMenuPayload payload) {
        setPayload(payload, null);
    }

    public void setPayload(
            ToolUpgradeMenuPayload payload,
            String selectedUpgradeId
    ) {
        this.payload = payload;

        upgradesScroll.clearChildren();
        requirementsScroll.clearChildren();
        resultWrapper.clearChildren();

        selectedElement = null;

        if (payload == null) {
            currentToolName.setValue("Нет данных");
            currentUpgradeValue.setValue("");
            currentToolDisplay.reset();
            return;
        }

        balanceLayout.setResources(payload.getBalances());

        Tool tool = payload.getTool();

        if (tool == null) {
            currentToolName.setValue("Инструмент не найден");
            currentUpgradeValue.setValue("");
            currentToolDisplay.reset();
            return;
        }

        currentToolName.setValue(tool.getDisplayName());
        renderCurrentTool(tool);

        ToolUpgradeOptionElement elementToSelect = null;

        if (payload.getUpgrades() != null) {
            for (ToolUpgradeView upgrade : payload.getUpgrades()) {
                ToolUpgradeOptionElement element =
                        createUpgradeElement(upgrade);

                upgradesScroll.addChild(element);

                if (Objects.equals(
                        upgrade.getId(),
                        selectedUpgradeId
                )) {
                    elementToSelect = element;
                }
            }
        }

        if (elementToSelect == null
                && upgradesScroll.getChildCount() > 0) {
            elementToSelect =
                    (ToolUpgradeOptionElement)
                            upgradesScroll.getChild(0);
        }

        if (elementToSelect != null) {
            select(elementToSelect);
        } else {
            currentUpgradeValue.setValue(
                    "У инструмента нет улучшений"
            );

            requirementsScroll.addChild(
                    new ToolUpgradeStatusElement(
                            "Нет доступных улучшений",
                            false
                    )
            );
        }
    }

    private void renderCurrentTool(Tool tool) {
        currentToolDisplay.reset();

        if (!(tool.getDisplay() instanceof ItemDisplay)) {
            currentToolDisplay.apply(tool);
            return;
        }

        ItemDisplay itemDisplay =
                (ItemDisplay) tool.getDisplay();

        ItemStack source = itemDisplay.getItem();

        if (source == null) {
            currentToolDisplay.apply(tool);
            return;
        }

        ItemStack item = source.copy();
        removeEnchantmentGlint(item);

        currentToolDisplay.setItem(item);
    }

    private static void removeEnchantmentGlint(ItemStack item) {
        NBTTagCompound tag = item.getTagCompound();

        if (tag != null) {
            tag.remove("ench");
        }
    }

    private ToolUpgradeOptionElement createUpgradeElement(
            ToolUpgradeView upgrade
    ) {
        ToolUpgradeOptionElement element =
                new ToolUpgradeOptionElement(upgrade);

        element.registerEvent(
                ButtonLeftActionEvent.class,
                event -> select(element)
        );

        return element;
    }

    private void select(ToolUpgradeOptionElement element) {
        if (selectedElement == element || payload == null) {
            return;
        }

        if (selectedElement != null) {
            selectedElement.setSelected(false);
        }

        selectedElement = element;
        selectedElement.setSelected(true);

        ToolUpgradeView upgrade = element.getUpgrade();

        currentUpgradeValue.setValue(
                upgrade.getDisplayName()
                        + ": "
                        + upgrade.getCurrentValue()
        );

        renderRequirements(upgrade);

        resultWrapper.clearChildren();
        resultWrapper.addChild(
                new ToolUpgradeDetailsElement(
                        payload.getTool(),
                        upgrade
                )
        );
    }

    private void renderRequirements(
            ToolUpgradeView upgrade
    ) {
        requirementsScroll.clearChildren();

        if (upgrade.isMaximumLevel()) {
            requirementsScroll.addChild(
                    new ToolUpgradeStatusElement(
                            "Достигнут максимальный уровень",
                            true
                    )
            );
            return;
        }

        if (upgrade.getConditions() == null
                || upgrade.getConditions().isEmpty()) {
            requirementsScroll.addChild(
                    new ToolUpgradeStatusElement(
                            "Дополнительных требований нет",
                            true
                    )
            );
            return;
        }

        for (ToolUpgradeConditionView condition
                : upgrade.getConditions()) {
            requirementsScroll.addChild(
                    new ToolUpgradeConditionElement(condition)
            );
        }
    }

    public String getSelectedUpgradeId() {
        return selectedElement == null
                ? null
                : selectedElement.getUpgrade().getId();
    }

    public double getScrollProgress() {
        return upgradesScroll.getScrollProgress();
    }

    public void setScrollProgress(double progress) {
        upgradesScroll.setScrollProgress(progress);
    }

    public boolean isShowingTool(String toolName) {
        return payload != null
                && payload.getTool() != null
                && Objects.equals(
                payload.getTool().getName(),
                toolName
        );
    }
}