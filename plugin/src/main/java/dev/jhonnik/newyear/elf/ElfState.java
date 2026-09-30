package dev.jhonnik.newyear.elf;

import dev.matswuuu.simulator.number.BigNumber;
import lombok.Data;

import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

@Data
public class ElfState {

    private UUID id = UUID.randomUUID();

    private Map<ElfUpgradeType, Integer> upgradeLevels = new EnumMap<>(ElfUpgradeType.class);

    private Map<String, BigNumber> storedResources = new LinkedHashMap<>();

    private boolean paused;

    private ElfActionState action;

    public int getUpgradeLevel(ElfUpgradeType type) {
        if (upgradeLevels == null) {
            upgradeLevels = new EnumMap<>(ElfUpgradeType.class);
        }

        return upgradeLevels.getOrDefault(type, 0);
    }

    public void setUpgradeLevel(ElfUpgradeType type, int level) {
        if (upgradeLevels == null) {
            upgradeLevels = new EnumMap<>(ElfUpgradeType.class);
        }

        if (level <= 0) {
            upgradeLevels.remove(type);
            return;
        }

        upgradeLevels.put(type, level);
    }

    public Map<String, BigNumber> getStoredResources() {
        if (storedResources == null) {
            storedResources = new LinkedHashMap<>();
        }

        return storedResources;
    }

    public BigNumber getStoredAmount() {
        BigNumber result = new BigNumber();

        for (BigNumber amount :
                getStoredResources().values()) {
            if (amount != null && amount.greaterThan(BigNumber.ZERO)) {
                result.add(amount);
            }
        }

        return result;
    }

    public void addStoredResource(String resourceName, BigNumber amount) {
        if (resourceName == null
                || resourceName.isBlank()
                || amount == null
                || !amount.greaterThan(
                BigNumber.ZERO
        )) {
            return;
        }

        getStoredResources()
                .computeIfAbsent(resourceName, ignored -> new BigNumber())
                .add(amount);
    }

    public boolean hasActiveAction() {
        return action != null;
    }

    public boolean isWorking() {
        return action != null && action.getType() == ElfActionType.WORK;
    }

    public boolean isDelivering() {
        return action != null && action.getType() == ElfActionType.DELIVERY;
    }

    public void clearAction() {
        action = null;
    }

    public void clearStoredResources() {
        getStoredResources().clear();
    }
}