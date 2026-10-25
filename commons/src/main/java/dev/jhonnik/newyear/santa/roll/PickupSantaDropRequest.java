package dev.jhonnik.newyear.santa.roll;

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

    private UUID requestId;
    private UUID dropId;
}