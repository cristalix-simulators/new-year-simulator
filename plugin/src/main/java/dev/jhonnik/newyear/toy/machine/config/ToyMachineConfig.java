package dev.jhonnik.newyear.toy.machine.config;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.List;

@Data
public class ToyMachineConfig {

    @Valid
    @NotEmpty
    private List<ToyMachineDefinition> toyMachines;
}
