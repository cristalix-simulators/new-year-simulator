package dev.jhonnik.newyear.toy.machine;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ToyMachineUsePayload {

    public static final String CHANNEL = "sim:toy-machine-use";

    private UUID machineId;
}
