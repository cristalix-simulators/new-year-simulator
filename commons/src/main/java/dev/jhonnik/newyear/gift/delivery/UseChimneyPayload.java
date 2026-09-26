package dev.jhonnik.newyear.gift.delivery;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class UseChimneyPayload {

    public static final String CHANNEL = "sim:use-chimney";
    private UUID markerId;
}
