package dev.jhonnik.newyear.santa.menu;

import dev.jhonnik.newyear.gift.Gift;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class SantaBagMenuPayload {

    public static final String CHANNEL = "nye:santa-bag-menu";

    private UUID requestId;
    private String worldId;

    private List<Gift> gifts;

    private int progress;
    private int target;
    private int acceptedCount;

    private boolean canContribute;
    private String error;
}