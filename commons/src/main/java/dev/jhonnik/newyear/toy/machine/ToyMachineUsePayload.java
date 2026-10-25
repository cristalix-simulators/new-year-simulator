package dev.jhonnik.newyear.toy.machine;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ToyMachineUsePayload {

    public static final String CHANNEL = "sim:toy-machine-use";

    private UUID machineId;
}
