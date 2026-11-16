package dev.jhonnik.newyear.flower;

import dev.jhonnik.newyear.NewYearChannel;

import com.google.gson.annotations.SerializedName;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class FlowerBloomPayload {

    public static final String CHANNEL = NewYearChannel.CHANNEL_FLOWER_BLOOM;

    @SerializedName("active")
    private boolean active;
    @SerializedName("flowerId")
    private UUID flowerId;

    public static FlowerBloomPayload hidden() {
        return new FlowerBloomPayload(false, null);
    }
}
