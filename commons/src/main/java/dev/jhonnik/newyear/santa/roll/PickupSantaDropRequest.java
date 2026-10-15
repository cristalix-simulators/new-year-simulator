package dev.jhonnik.newyear.santa.roll;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class PickupSantaDropRequest {

    public static final String CHANNEL = "nye:santa-pickup";

    private UUID requestId;
    private UUID dropId;
}