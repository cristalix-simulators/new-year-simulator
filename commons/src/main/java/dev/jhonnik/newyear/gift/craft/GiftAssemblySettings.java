package dev.jhonnik.newyear.gift.craft;

import com.google.gson.annotations.SerializedName;
import dev.jhonnik.newyear.gift.GiftWrapping;
import lombok.Data;

@Data
public class GiftAssemblySettings {
    @SerializedName("pressureRise")
    private double pressureRise = 45;
    @SerializedName("pressureFall")
    private double pressureFall = 35;
    @SerializedName("pressureMin")
    private double pressureMin = 40;
    @SerializedName("pressureMax")
    private double pressureMax = 70;
    @SerializedName("pressureOverload")
    private double pressureOverload = 90;
    @SerializedName("pressureWorkSeconds")
    private double pressureWorkSeconds = 1.2;
    @SerializedName("stampMin")
    private double stampMin = 35;
    @SerializedName("stampMax")
    private double stampMax = 65;
    @SerializedName("stampPeriodSeconds")
    private double stampPeriodSeconds = 2.8;
    @SerializedName("twistTurns")
    private double twistTurns = 1;
    @SerializedName("alignTolerance")
    private double alignTolerance = 3.0;
    @SerializedName("tableModel")
    private String tableModel = "bedrock/gifts/assembly/table.model";
    @SerializedName("pressModel")
    private String pressModel = "bedrock/gifts/assembly/press.model";
    @SerializedName("boxModel")
    private String boxModel = "bedrock/gifts/assembly/box.model";
    @SerializedName("sackModel")
    private String sackModel = "bedrock/gifts/assembly/sack.model";
    @SerializedName("candyModel")
    private String candyModel = "bedrock/gifts/assembly/candy.model";
    @SerializedName("pressBoxModel")
    private String pressBoxModel = "bedrock/gifts/assembly/press_box.model";
    @SerializedName("modelScale")
    private double modelScale = 5.0;
    @SerializedName("pitch")
    private double pitch = -20;
    @SerializedName("yaw")
    private double yaw = 35;

    public String model(GiftWrapping wrapping) {
        switch (wrapping.canonical()) {
            case SACK: return sackModel;
            case CANDY: return candyModel;
            case PRESS: return pressBoxModel;
            default: return boxModel;
        }
    }
}
