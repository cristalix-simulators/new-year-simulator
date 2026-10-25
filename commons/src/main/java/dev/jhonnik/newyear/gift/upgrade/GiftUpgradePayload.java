package dev.jhonnik.newyear.gift.upgrade;

import dev.jhonnik.newyear.gift.Gift;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class GiftUpgradePayload {

    public static final String REQUEST = "sim:gift-up";
    public static final String OPEN = "sim:gift-up-open";
    public static final String UPDATE = "sim:gift-up-update";

    private GiftUpgradePayload() {
    }

    public enum Action {
        PREVIEW,
        UPGRADE,
        REFRESH,
        CLOSE
    }

    public enum Result {
        VIEW,
        SUCCESS,
        FAILURE,
        ERROR
    }

    @Getter
    @Setter
    @NoArgsConstructor
    public static class Request {
        private UUID requestId;
        private UUID sessionId;
        private Action action;
        private UUID giftId;
        private UUID offerId;
        private double percent;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    public static class View {
        private UUID requestId;
        private UUID sessionId;
        private UUID selectedGiftId;
        private UUID offerId;

        private List<Gift> gifts = new ArrayList<>();
        private Gift preview;
        private double percent = 50.0;

        private Result result = Result.VIEW;
        private String message = "";
    }
}
