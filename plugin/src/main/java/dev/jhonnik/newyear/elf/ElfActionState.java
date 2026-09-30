package dev.jhonnik.newyear.elf;

import dev.matswuuu.simulator.number.BigNumber;
import lombok.Data;

@Data
public class ElfActionState {

    private ElfActionType type;

    private long startedAt;
    private long finishesAt;

    private String resourceName;
    private BigNumber producedAmount;

    public static ElfActionState toWork(String resourceName) {
        requireResourceName(resourceName);

        ElfActionState result = new ElfActionState();
        result.setType(ElfActionType.TO_WORK);
        result.setResourceName(resourceName);
        return result;
    }

    public static ElfActionState work(
            long startedAt,
            long finishesAt,
            String resourceName,
            BigNumber producedAmount
    ) {
        requireValidTime(startedAt, finishesAt);
        requireResourceName(resourceName);

        if (producedAmount == null || !producedAmount.greaterThan(BigNumber.ZERO)) {
            throw new IllegalArgumentException("Elf work amount must be positive");
        }

        ElfActionState result = new ElfActionState();
        result.setType(ElfActionType.WORK);
        result.setStartedAt(startedAt);
        result.setFinishesAt(finishesAt);
        result.setResourceName(resourceName);
        result.setProducedAmount(producedAmount.copy());
        return result;
    }

    public static ElfActionState toDelivery() {
        ElfActionState result = new ElfActionState();
        result.setType(ElfActionType.TO_DELIVERY);
        return result;
    }

    public static ElfActionState delivery(long startedAt, long finishesAt) {
        requireValidTime(startedAt, finishesAt);

        ElfActionState result = new ElfActionState();
        result.setType(ElfActionType.DELIVERY);
        result.setStartedAt(startedAt);
        result.setFinishesAt(finishesAt);
        return result;
    }

    public boolean isMoving() {
        return type == ElfActionType.TO_WORK || type == ElfActionType.TO_DELIVERY;
    }

    public boolean isTimed() {
        return type == ElfActionType.WORK || type == ElfActionType.DELIVERY;
    }

    private static void requireResourceName(String resourceName) {
        if (resourceName == null || resourceName.isBlank()) {
            throw new IllegalArgumentException("Elf work resource is empty");
        }
    }

    private static void requireValidTime(long startedAt, long finishesAt) {
        if (startedAt <= 0 || finishesAt <= startedAt) {
            throw new IllegalArgumentException(
                    "Invalid elf action time: startedAt="
                            + startedAt
                            + ", finishesAt="
                            + finishesAt
            );
        }
    }
}