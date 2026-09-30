package dev.jhonnik.newyear.elf;

public record ElfStats(
        double efficiency,
        double capacity,
        long cycleDurationMillis,
        long deliveryDurationMillis,
        double energyPerCycle
) {
}
