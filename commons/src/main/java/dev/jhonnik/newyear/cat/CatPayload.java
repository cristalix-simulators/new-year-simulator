package dev.jhonnik.newyear.cat;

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

    private UUID requestId;
    private UUID playerId;
    private long revision;

    private String balance;
    private String equippedCatId;
    private String error;

    private List<Cat> cats = new ArrayList<>();

    public enum Source {
        SNOWFLAKES,
        REWARD,
        DONATE
    }

    public enum Action {
        STATE,
        BUY,
        EQUIP,
        UNEQUIP
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Request {

        private UUID requestId;
        private Action action;
        private String catId;

        private long quotedPrice;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Cat {

        private String id;
        private String title;
        private String texture;

        private int frames;
        private int frameDurationMs;

        private Source source;
        private long price;
        private String description;
        private String productId;

        private boolean owned;
    }
}