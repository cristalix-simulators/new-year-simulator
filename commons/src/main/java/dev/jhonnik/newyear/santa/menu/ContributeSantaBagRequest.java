package dev.jhonnik.newyear.santa.menu;

import com.google.gson.annotations.SerializedName;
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
public class ContributeSantaBagRequest {

    public static final String CHANNEL = "nye:san-bag-contrib";

    @SerializedName("requestId")
    private UUID requestId;
    @SerializedName("worldId")
    private String worldId;
    @SerializedName("giftIds")
    private List<UUID> giftIds;
}