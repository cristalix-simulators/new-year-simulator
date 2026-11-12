package dev.jhonnik.newyear.elf;

import dev.jhonnik.newyear.gift.config.persistent.GiftDocument;
import dev.matswuuu.simulator.number.BigNumber;
import lombok.Data;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Data
public class ElfState {

    private UUID id = UUID.randomUUID();

    private Map<ElfUpgradeType, Integer> upgradeLevels = new EnumMap<>(ElfUpgradeType.class);

    private Map<String, BigNumber> storedResources = new LinkedHashMap<>();

    private boolean paused;

    private ElfActionState action;
    private List<GiftDocument> pendingGifts = new ArrayList<>();
    private boolean waitingForMaterials;
    private boolean inventoryFull;
    private ElfGiftSettings giftSettings = new ElfGiftSettings();

    public ElfGiftSettings getGiftSettings() {
        if (giftSettings == null) {
            giftSettings = new ElfGiftSettings();
        }
        return giftSettings;
    }

    public List<GiftDocument> getPendingGifts() {
        if (pendingGifts == null) {
            pendingGifts = new ArrayList<>();
        }
        return pendingGifts;
    }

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
        BigNumber result = new BigNumber(getPendingGifts().size());

        for (BigNumber amount :
                getStoredResources().values()) {
            if (amount != null && amount.greaterThan(BigNumber.ZERO)) {
                result = result.add(amount);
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

        getStoredResources().merge(resourceName, amount, BigNumber::add);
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
