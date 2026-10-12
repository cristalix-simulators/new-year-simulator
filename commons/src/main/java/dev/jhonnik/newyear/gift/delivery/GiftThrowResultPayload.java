package dev.jhonnik.newyear.gift.delivery;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class GiftThrowResultPayload {

    public static final String CHANNEL = "sim:g-throw-result";

    private UUID attemptId;
    private Result result;

    private int combo;
    private double comboBonus;
    private String reward;

    private double x;
    private double y;
    private double z;

    public enum Result {
        HIT,
        PERFECT,
        MISS,
        CANCELLED
    }
}