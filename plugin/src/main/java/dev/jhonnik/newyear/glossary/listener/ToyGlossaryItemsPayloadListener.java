package dev.jhonnik.newyear.glossary.listener;

import dev.jhonnik.newyear.gift.GiftPriceBonusCalculator;
import dev.jhonnik.newyear.gift.config.GiftConfig;
import dev.jhonnik.newyear.gift.config.GiftPriceBonusesDefinition;
import dev.jhonnik.newyear.glossary.ToyGlossaryMenuPayload;
import dev.jhonnik.newyear.toy.Toy;
import dev.jhonnik.newyear.toy.ToyCondition;
import dev.jhonnik.newyear.toy.config.ToyConfig;
import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.message.MessageService;
import dev.matswuuu.message.PayloadListener;
import dev.matswuuu.simulator.glossary.GlossaryMenu;
import dev.matswuuu.simulator.glossary.GlossaryMenuPayload;
import dev.matswuuu.simulator.random.IntRange;
import dev.matswuuu.simulator.stat.range.StatRangeSet;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class ToyGlossaryItemsPayloadListener
        implements PayloadListener<GlossaryMenuPayload> {

    private final GlossaryMenu glossaryMenu;
    private final MessageService messageService;
    private final ConfigSupplier<ToyConfig> toyConfig;
    private final ConfigSupplier<GiftConfig> giftConfig;

    public ToyGlossaryItemsPayloadListener(
            GlossaryMenu glossaryMenu,
            MessageService messageService,
            ConfigSupplier<ToyConfig> toyConfig,
            ConfigSupplier<GiftConfig> giftConfig
    ) {
        this.glossaryMenu = glossaryMenu;
        this.messageService = messageService;
        this.toyConfig = toyConfig;
        this.giftConfig = giftConfig;
    }

    @Override
    public @NotNull String getChannel() {
        return ToyGlossaryMenuPayload.REQUEST_TOY_GLOSSARY;
    }

    @Override
    public void onMessage(@NotNull Player player, @NotNull GlossaryMenuPayload request) {
        ToyGlossaryMenuPayload response = new ToyGlossaryMenuPayload();
        response.setCategory(Toy.TYPE);
        response.setOffset(request.getOffset());
        response.setToyObjects(new ArrayList<>());

        if (!Toy.TYPE.equals(request.getCategory()) || request.getOffset() < 0) {
            messageService.send(
                    player,
                    ToyGlossaryMenuPayload.RESPONSE_TOY_GLOSSARY,
                    response
            );
            return;
        }

        ToyConfig toys = toyConfig.get();
        GiftPriceBonusesDefinition bonuses = giftConfig.get().getPriceBonuses();

        List<GlossaryMenuPayload.ObjectData> baseItems = glossaryMenu.buildItems(
                player.getBungeePlayer(),
                Toy.TYPE,
                request.getOffset()
        );

        List<ToyGlossaryMenuPayload.ToyObjectData> items = new ArrayList<>(baseItems.size());

        for (GlossaryMenuPayload.ObjectData base : baseItems) {
            items.add(toToy(base, toys, bonuses));
        }

        response.setTotal(glossaryMenu.countItems(Toy.TYPE));
        response.setToyObjects(items);

        messageService.send(
                player,
                ToyGlossaryMenuPayload.RESPONSE_TOY_GLOSSARY,
                response
        );
    }

    private ToyGlossaryMenuPayload.ToyObjectData toToy(
            GlossaryMenuPayload.ObjectData base,
            ToyConfig toys,
            GiftPriceBonusesDefinition bonuses
    ) {
        ToyGlossaryMenuPayload.ToyObjectData data = new ToyGlossaryMenuPayload.ToyObjectData();

        data.setName(base.getName());
        data.setDisplayName(base.getDisplayName());
        data.setDisplay(base.getDisplay());
        data.setRarity(toys.getToys().stream()
                .filter(toy -> toy.getName().equals(base.getName()))
                .findFirst().orElseThrow().getRarity());
        data.setLocation(base.getLocation());
        data.setAvailable(base.isAvailable());

        StatRangeSet emptyStats = new StatRangeSet();
        emptyStats.setCount(new IntRange(0, 0));
        emptyStats.setStats(Collections.emptySet());
        data.setStats(emptyStats);

        double minWeight = roundWeight(Math.min(toys.getMinWeight(), toys.getMaxWeight()));
        double maxWeight = roundWeight(Math.max(toys.getMinWeight(), toys.getMaxWeight()));

        double minConditionBonus = Double.POSITIVE_INFINITY;
        double maxConditionBonus = Double.NEGATIVE_INFINITY;

        for (var entry : toys.getConditions().entrySet()) {
            if (entry.getValue() == null || entry.getValue() <= 0) {
                continue;
            }

            ToyCondition condition = entry.getKey();
            double bonus = GiftPriceBonusCalculator.conditionBonus(bonuses, condition);

            minConditionBonus = Math.min(minConditionBonus, bonus);
            maxConditionBonus = Math.max(maxConditionBonus, bonus);
        }

        if (!Double.isFinite(minConditionBonus)) {
            throw new IllegalStateException("No toy conditions with positive selection weight.");
        }

        double minWeightBonus = GiftPriceBonusCalculator.weightBonus(bonuses, minWeight);
        double maxWeightBonus = GiftPriceBonusCalculator.weightBonus(bonuses, maxWeight);

        data.setMinWeight(minWeight);
        data.setMaxWeight(maxWeight);
        data.setMinConditionBonus(minConditionBonus);
        data.setMaxConditionBonus(maxConditionBonus);
        data.setMinWeightBonus(minWeightBonus);
        data.setMaxWeightBonus(maxWeightBonus);
        data.setMinTotalBonus(minConditionBonus + minWeightBonus);
        data.setMaxTotalBonus(maxConditionBonus + maxWeightBonus);
        data.setConditions(buildConditions(toys, bonuses));

        return data;
    }

    private List<ToyGlossaryMenuPayload.ConditionData> buildConditions(
            ToyConfig toys,
            GiftPriceBonusesDefinition bonuses
    ) {
        List<ToyGlossaryMenuPayload.ConditionData> result = new ArrayList<>();

        for (ToyCondition condition : ToyCondition.values()) {
            Integer selectionWeight = toys.getConditions().get(condition);
            if (selectionWeight == null || selectionWeight <= 0) {
                continue;
            }

            ToyGlossaryMenuPayload.ConditionData data = new ToyGlossaryMenuPayload.ConditionData();

            data.setCondition(condition);
            data.setPriceBonus(GiftPriceBonusCalculator.conditionBonus(bonuses, condition));

            result.add(data);
        }

        return result;
    }

    private static double roundWeight(double weight) {
        return Math.round(weight * 100.0) / 100.0;
    }
}