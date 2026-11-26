package dev.jhonnik.newyear.cat;

import com.google.gson.annotations.SerializedName;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class CatPayload {

    public static final String REQUEST_CHANNEL = "nye:cat-request";
    public static final String CHANNEL = "nye:cat-state";
    public static final String DELIVERED_GIFTS_CHANNEL = "nye:cat-delivered-gifts";

    @SerializedName("requestId")
    private UUID requestId;
    @SerializedName("playerId")
    private UUID playerId;
    @SerializedName("revision")
    private long revision;

    public static final String FLOWERS_STAT = "cat.flowersCollected";
    public static final String WOOD_STAT = "cat.woodCollected";

    @SerializedName("flowersCollected")
    private long flowersCollected;
    @SerializedName("woodCollected")
    private long woodCollected;
    @SerializedName("giftsDelivered")
    private long giftsDelivered;

    @SerializedName("balance")
    private String balance;
    @SerializedName("equippedCatId")
    private String equippedCatId;
    @SerializedName("error")
    private String error;

    @SerializedName("cats")
    private List<Cat> cats = new ArrayList<>();

    public enum Source {
        @SerializedName("SNOWFLAKES") SNOWFLAKES,
        @SerializedName("REWARD") REWARD,
        @SerializedName("DONATE") DONATE
    }

    public enum Action {
        @SerializedName("STATE") STATE,
        @SerializedName("BUY") BUY,
        @SerializedName("EQUIP") EQUIP,
        @SerializedName("UNEQUIP") UNEQUIP
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Request {

        @SerializedName("requestId")
        private UUID requestId;
        @SerializedName("action")
        private Action action;
        @SerializedName("catId")
        private String catId;

        @SerializedName("quotedPrice")
        private long quotedPrice;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Cat {

        @SerializedName("id")
        private String id;
        @SerializedName("title")
        private String title;
        @SerializedName("texture")
        private String texture;

        @SerializedName("frames")
        private int frames;
        @SerializedName("frameDurationMs")
        private int frameDurationMs;

        @SerializedName("source")
        private Source source;
        @SerializedName("price")
        private long price;
        @SerializedName("description")
        private String description;
        @SerializedName("productId")
        private String productId;

        @SerializedName("owned")
        private boolean owned;
        @SerializedName("affordable")
        private boolean affordable;
    }
}