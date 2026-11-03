package dev.jhonnik.newyear.artifact;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ArtifactUpdatePayload {

    public static final String CHANNEL = "nye:artifact-update";
    private UUID itemId;
    private boolean selected;
    private boolean locked;
}
