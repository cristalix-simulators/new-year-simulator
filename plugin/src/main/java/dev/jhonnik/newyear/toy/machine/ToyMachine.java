package dev.jhonnik.newyear.toy.machine;

import dev.jhonnik.newyear.toy.machine.config.ToyMachineDefinition;

public record ToyMachine(
        ToyMachineDefinition definition,
        ToyMachineVisualObject visual
) {
}
