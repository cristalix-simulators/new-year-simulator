package dev.jhonnik.newyear.artifact;

import com.google.gson.annotations.SerializedName;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ArtifactUpdatePayload {

    public static final String CHANNEL = "nye:artifact-update";
    @SerializedName("itemId")
    private UUID itemId;
    @SerializedName("selected")
    private boolean selected;
    @SerializedName("locked")
    private boolean locked;
}
