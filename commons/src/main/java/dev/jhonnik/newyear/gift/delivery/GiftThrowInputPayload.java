package dev.jhonnik.newyear.gift.delivery;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class GiftThrowInputPayload {

    public static final String CHANNEL = "sim:g-throw-input";

    private UUID attemptId;
    private Action action;

    public enum Action {
        START,
        RELEASE,
        CANCEL
    }
}