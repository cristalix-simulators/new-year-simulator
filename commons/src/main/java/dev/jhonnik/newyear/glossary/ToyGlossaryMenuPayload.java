package dev.jhonnik.newyear.glossary;

import dev.jhonnik.newyear.toy.ToyCondition;
import dev.matswuuu.simulator.glossary.GlossaryMenuPayload;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@EqualsAndHashCode(callSuper = true)
public class ToyGlossaryMenuPayload extends GlossaryMenuPayload {

    public static final String REQUEST_TOY_GLOSSARY = "nye:req-gl-toy";
    public static final String RESPONSE_TOY_GLOSSARY = "nye:res-gl-toy";

    private List<ToyObjectData> toyObjects;
    @Data
    @NoArgsConstructor
    @EqualsAndHashCode(callSuper = true)
    public static class ToyObjectData extends GlossaryMenuPayload.ObjectData {

        private List<ConditionData> conditions;

        private double minWeight;
        private double maxWeight;

        private double minConditionBonus;
        private double maxConditionBonus;

        private double minWeightBonus;
        private double maxWeightBonus;

        private double minTotalBonus;
        private double maxTotalBonus;
    }

    @Data
    @NoArgsConstructor
    public static class ConditionData {

        private ToyCondition condition;
        private double priceBonus;
    }
}