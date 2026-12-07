package dev.jhonnik.newyear.patron;

import lombok.Data;

import java.util.*;

@Data
public class PatronState {

    private Set<String> owned = new LinkedHashSet<>();
    private Map<Integer, String> equipped = new LinkedHashMap<>();

    /**
     * Keys and fragments saved before they became resources of the inventory, moved there when the player joins.
     */
    private long keys;
    private int fragments;
    private boolean questSlotUnlocked;

    private long revision;
    private long rollingUntil;

    private Map<UUID, Roll> rolls = new LinkedHashMap<>();

    public PatronState copy() {
        PatronState copy = new PatronState();

        copy.setOwned(new LinkedHashSet<>(owned));
        copy.setEquipped(new LinkedHashMap<>(equipped));
        copy.setKeys(keys);
        copy.setFragments(fragments);
        copy.setQuestSlotUnlocked(questSlotUnlocked);
        copy.setRevision(revision);
        copy.setRollingUntil(rollingUntil);
        copy.setRolls(new LinkedHashMap<>(rolls));

        return copy;
    }

    @Data
    public static class Roll {
        private String patronId;
        private boolean duplicate;
        private int awardedFragments;
        private long createdKeys;
        private long endsAt;
    }
}
