package dev.jhonnik.newyear.gift.upgrade;

import dev.jhonnik.newyear.NewYearChannel;

import com.google.gson.annotations.SerializedName;
import dev.jhonnik.newyear.gift.Gift;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.awakening.AwakeningProtectionCatalyst;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class GiftUpgradePayload {

    public static final String REQUEST = NewYearChannel.CHANNEL_GIFT_UP;
    public static final String OPEN = NewYearChannel.CHANNEL_GIFT_UP_OPEN;
    public static final String UPDATE = NewYearChannel.CHANNEL_GIFT_UP_UPDATE;

    private GiftUpgradePayload() {
    }

    public enum Action {
        @SerializedName("PREVIEW") PREVIEW,
        @SerializedName("UPGRADE") UPGRADE,
        @SerializedName("REFRESH") REFRESH,
        @SerializedName("CLOSE") CLOSE
    }

    public enum Result {
        @SerializedName("VIEW") VIEW,
        @SerializedName("SUCCESS") SUCCESS,
        @SerializedName("FAILURE") FAILURE,
        @SerializedName("PROTECTED") PROTECTED,
        @SerializedName("ERROR") ERROR
    }

    @Getter
    @Setter
    @NoArgsConstructor
    public static class Request {
        @SerializedName("requestId")
        private UUID requestId;
        @SerializedName("sessionId")
        private UUID sessionId;
        @SerializedName("action")
        private Action action;
        @SerializedName("giftId")
        private UUID giftId;
        @SerializedName("offerId")
        private UUID offerId;
        @SerializedName("percent")
        private double percent;
        @SerializedName("useProtectionCatalyst")
        private boolean useProtectionCatalyst;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    public static class View {
        @SerializedName("requestId")
        private UUID requestId;
        @SerializedName("sessionId")
        private UUID sessionId;
        @SerializedName("selectedGiftId")
        private UUID selectedGiftId;
        @SerializedName("offerId")
        private UUID offerId;

        @SerializedName("gifts")
        private List<Gift> gifts = new ArrayList<>();
        @SerializedName("preview")
        private Gift preview;
        @SerializedName("percent")
        private double percent = 50.0;
        @SerializedName("useProtectionCatalyst")
        private boolean useProtectionCatalyst;
        @SerializedName("protectionCrystals")
        private BigNumber protectionCrystals = BigNumber.ZERO;
        @SerializedName("protectionCatalyst")
        private AwakeningProtectionCatalyst protectionCatalyst;

        @SerializedName("result")
        private Result result = Result.VIEW;
        @SerializedName("message")
        private String message = "";
    }
}
