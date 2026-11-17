package dev.jhonnik.newyear.glossary;

import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.jhonnik.newyear.i18n.NewYearI18n;
import dev.jhonnik.newyear.toy.ToyCondition;
import dev.matswuuu.simulator.element.StatsLayout;
import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.matswuuu.simulator.glossary.GlossaryMenuPayload;
import dev.matswuuu.simulator.glossary.GlossaryMenuPayload.ObjectData;
import dev.matswuuu.simulator.glossary.GlossaryPage;
import dev.matswuuu.simulator.stat.Stat;
import gg.cristalix.enginex.element.AbstractElement;
import gg.cristalix.enginex.element.Rectangle;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;
import gg.cristalix.enginex.element.mask.Mask;
import gg.cristalix.enginex.event.element.LayoutRescaleEvent;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

public class ToyGlossaryPage extends GlossaryPage {

    private final Text weightText = new Text();
    private final Text conditionBonusText = new Text();
    private final Text weightBonusText = new Text();
    private final Text totalBonusText = new Text();
    private final VerticalLayout conditionsLayout = new VerticalLayout();
    private final AbstractElement<?> conditionsBlock;

    public ToyGlossaryPage(String pageId) {
        super(pageId);

        VerticalLayout layout = rightScroll.getLayout();
        for (AbstractElement<?> child : new ArrayList<>(layout.getChildren())) {
            if (child instanceof StatsLayout) {
                layout.removeChild(child);
            }
        }

        rightScroll.addChild(createCharacteristicsBlock());
        conditionsBlock = createConditionsBlock();
        conditionsBlock.setEnabled(false);
        rightScroll.addChild(conditionsBlock);
    }

    private AbstractElement<?> createCharacteristicsBlock() {
        VerticalLayout layout = new VerticalLayout()
                .addChild(
                        createRow(0, NewYearI18n.GLOSSARY_TOY_GLOSSARY_PAGE_COLUMN_WEIGHT, weightText),
                        createRow(1, NewYearI18n.GLOSSARY_TOY_GLOSSARY_PAGE_COLUMN_CONDITION_BONUS, conditionBonusText),
                        createRow(2, NewYearI18n.GLOSSARY_TOY_GLOSSARY_PAGE_COLUMN_WEIGHT_BONUS, weightBonusText),
                        createRow(3, NewYearI18n.GLOSSARY_TOY_GLOSSARY_PAGE_COLUMN_PRICE_BONUS, totalBonusText)
                );

        Mask mask = new Mask()
                .setOutlineColor(AbstractMenu.outlineColor(AbstractMenu.BACKGROUND_COLOR))
                .setSize(layout.getSize())
                .addChild(layout);

        layout.registerEvent(
                LayoutRescaleEvent.class,
                event -> mask.setSize(layout.getSize())
        );

        return AbstractMenu.getBlock(NewYearI18n.GLOSSARY_TOY_GLOSSARY_PAGE_STATS, 766 - 28, mask)
                .setInset(14)
                .setColor(AbstractMenu.BACKGROUND_COLOR);
    }

    private AbstractElement<?> createConditionsBlock() {
        Mask mask = new Mask()
                .setOutlineColor(AbstractMenu.outlineColor(AbstractMenu.BACKGROUND_COLOR))
                .setSize(conditionsLayout.getSize())
                .addChild(conditionsLayout);

        conditionsLayout.registerEvent(
                LayoutRescaleEvent.class,
                event -> mask.setSize(conditionsLayout.getSize())
        );

        return AbstractMenu.getBlock(
                        NewYearI18n.GLOSSARY_TOY_GLOSSARY_PAGE_TOY_CONDITIONS,
                        766 - 28,
                        mask
                )
                .setInset(14)
                .setColor(AbstractMenu.BACKGROUND_COLOR);
    }

    private void updateConditions(List<ToyGlossaryMenuPayload.ConditionData> conditions) {
        conditionsLayout.clearChildren();

        if (conditions == null || conditions.isEmpty()) {
            conditionsBlock.setEnabled(false);
            return;
        }

        int index = 0;

        for (ToyGlossaryMenuPayload.ConditionData data : conditions) {
            ToyCondition condition = data.getCondition();
            double bonus = data.getPriceBonus();

            String bonusText = Stat.getColor(bonus * 100)
                    + Stat.getPrefix(bonus * 100)
                    + format(bonus, 100)
                    + "%§r";

            conditionsLayout.addChild(
                    createRow(
                            index++,
                            SimulatorI18n.of(NewYearI18n.COMMON_COLORED_NAME, "\uE34C " + condition.getColor(), condition.getDisplayName()),
                            new Text(bonusText)
                    )
            );
        }

        conditionsBlock.setEnabled(true);
    }

    private Rectangle createRow(int index, String title, Text value) {
        Text titleText = new Text(title)
                .setPos(new V3(14, 0))
                .setOriginAndAlign(Relative.LEFT);

        value.setPos(new V3(-14, 0))
                .setOriginAndAlign(Relative.RIGHT);

        return new Rectangle()
                .setSize(new V3(766 - 28, 48))
                .setColor(index % 2 == 0 ? AbstractMenu.ROW_BACKGROUND : AbstractMenu.ROW_BACKGROUND_ALTERNATE)
                .addChild(titleText, value);
    }

    @Override
    protected boolean isRarityHighlightEnabled() {
        return true;
    }

    @Override
    protected GlossaryMenuPayload createRequest() {
        return new ToyGlossaryMenuPayload();
    }

    @Override
    protected Class<? extends GlossaryMenuPayload> responseType() {
        return ToyGlossaryMenuPayload.class;
    }

    @Override
    protected String requestChannel() {
        return ToyGlossaryMenuPayload.REQUEST_TOY_GLOSSARY;
    }

    @Override
    protected String responseChannel() {
        return ToyGlossaryMenuPayload.RESPONSE_TOY_GLOSSARY;
    }

    @Override
    protected List<ObjectData> extractObjects(GlossaryMenuPayload response) {
        List<ToyGlossaryMenuPayload.ToyObjectData> items = ((ToyGlossaryMenuPayload) response).getToyObjects();

        return items == null ? null : new ArrayList<ObjectData>(items);
    }

    @Override
    protected void onSelect(ObjectData objectData) {
        if (!(objectData instanceof ToyGlossaryMenuPayload.ToyObjectData)) {
            return;
        }

        ToyGlossaryMenuPayload.ToyObjectData toy = (ToyGlossaryMenuPayload.ToyObjectData) objectData;

        weightText.setValue(range(toy.getMinWeight(), toy.getMaxWeight(), 1,""));
        conditionBonusText.setValue(range(toy.getMinConditionBonus(), toy.getMaxConditionBonus(), 100, "%"));
        weightBonusText.setValue(range(toy.getMinWeightBonus(), toy.getMaxWeightBonus(), 100, "%"));
        totalBonusText.setValue(range(toy.getMinTotalBonus(), toy.getMaxTotalBonus(), 100, "%"));
        updateConditions(toy.getConditions());
    }

    private static String range(double min, double max, double multiplier, String suffix) {
        String from = format(min, multiplier) + suffix;
        String to = format(max, multiplier) + suffix;

        return SimulatorI18n.of(NewYearI18n.GLOSSARY_TOY_GLOSSARY_PAGE_RANGE, Stat.getColor(min * multiplier), from, Stat.getColor(max * multiplier), to);
    }

    private static String format(double value, double multiplier) {
        return BigDecimal.valueOf(value)
                .multiply(BigDecimal.valueOf(multiplier))
                .setScale(2, RoundingMode.HALF_UP)
                .stripTrailingZeros()
                .toPlainString();
    }
}