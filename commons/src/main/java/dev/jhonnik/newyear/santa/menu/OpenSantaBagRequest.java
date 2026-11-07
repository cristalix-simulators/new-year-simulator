package dev.jhonnik.newyear.santa.menu;

import com.google.gson.annotations.SerializedName;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class OpenSantaBagRequest {

    public static final String CHANNEL = "nye:santa-bag-open";

    @SerializedName("requestId")
    private UUID requestId;
    @SerializedName("worldId")
    private String worldId;
}