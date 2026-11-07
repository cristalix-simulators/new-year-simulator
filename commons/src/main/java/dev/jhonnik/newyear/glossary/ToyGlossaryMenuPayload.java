package dev.jhonnik.newyear.glossary;

import com.google.gson.annotations.SerializedName;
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

    @SerializedName("toyObjects")
    private List<ToyObjectData> toyObjects;
    @Data
    @NoArgsConstructor
    @EqualsAndHashCode(callSuper = true)
    public static class ToyObjectData extends GlossaryMenuPayload.ObjectData {

        @SerializedName("conditions")
        private List<ConditionData> conditions;

        @SerializedName("minWeight")
        private double minWeight;
        @SerializedName("maxWeight")
        private double maxWeight;

        @SerializedName("minConditionBonus")
        private double minConditionBonus;
        @SerializedName("maxConditionBonus")
        private double maxConditionBonus;

        @SerializedName("minWeightBonus")
        private double minWeightBonus;
        @SerializedName("maxWeightBonus")
        private double maxWeightBonus;

        @SerializedName("minTotalBonus")
        private double minTotalBonus;
        @SerializedName("maxTotalBonus")
        private double maxTotalBonus;
    }

    @Data
    @NoArgsConstructor
    public static class ConditionData {

        @SerializedName("condition")
        private ToyCondition condition;
        @SerializedName("priceBonus")
        private double priceBonus;
    }
}