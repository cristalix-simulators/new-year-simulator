package dev.jhonnik.newyear.gift.craft;

import dev.jhonnik.newyear.gift.GiftWrapping;
import lombok.Data;

@Data
public class GiftAssemblySettings {
    private double pressureRise = 45;
    private double pressureFall = 35;
    private double pressureMin = 40;
    private double pressureMax = 70;
    private double pressureOverload = 90;
    private double pressureWorkSeconds = 1.2;
    private double stampMin = 35;
    private double stampMax = 65;
    private double stampPeriodSeconds = 2.8;
    private double twistTurns = 1;
    private double alignTolerance = 3.0;
    private String tableModel = "bedrock/gifts/assembly/table.model";
    private String pressModel = "bedrock/gifts/assembly/press.model";
    private String boxModel = "bedrock/gifts/assembly/box.model";
    private String sackModel = "bedrock/gifts/assembly/sack.model";
    private String candyModel = "bedrock/gifts/assembly/candy.model";
    private String pressBoxModel = "bedrock/gifts/assembly/press_box.model";
    private double modelScale = 5.0;
    private double pitch = -20;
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
