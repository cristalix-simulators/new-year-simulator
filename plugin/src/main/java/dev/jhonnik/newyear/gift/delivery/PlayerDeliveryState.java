package dev.jhonnik.newyear.gift.delivery;

import java.util.HashMap;
import java.util.Map;

public final class PlayerDeliveryState {

    private final Map<String, String> targetByWorld = new HashMap<>();
    private final Map<String, String> lastDeliveredByWorld = new HashMap<>();

    public String getTargetId(String worldId) {
        return targetByWorld.get(worldId);
    }

    public void setTargetId(String worldId, String chimneyId) {
        targetByWorld.put(worldId, chimneyId);
    }

    public void removeTarget(String worldId) {
        targetByWorld.remove(worldId);
    }

    public String getLastDeliveredId(String worldId) {
        return lastDeliveredByWorld.get(worldId);
    }

    public void recordDelivery(String worldId, String chimneyId) {
        lastDeliveredByWorld.put(worldId, chimneyId);
    }
}
