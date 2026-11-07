package dev.jhonnik.newyear.santa.roll;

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
public class PickupSantaDropRequest {

    public static final String CHANNEL = "nye:santa-pickup";

    @SerializedName("requestId")
    private UUID requestId;
    @SerializedName("dropId")
    private UUID dropId;
}