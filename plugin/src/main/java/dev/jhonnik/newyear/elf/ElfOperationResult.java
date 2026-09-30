package dev.jhonnik.newyear.elf;

import dev.matswuuu.simulator.number.BigNumber;

public record ElfOperationResult(
        ElfOperationStatus status,
        BigNumber balance
) {

    public boolean successful() {
        return status == ElfOperationStatus.SUCCESS;
    }

    public static ElfOperationResult of(ElfOperationStatus status, BigNumber balance) {
        if (status == null) {
            throw new IllegalArgumentException("Elf operation status is null");
        }

        return new ElfOperationResult(status, balance == null ? new BigNumber() : balance.copy());
    }
}