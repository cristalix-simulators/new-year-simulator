package dev.jhonnik.newyear.cat;

import lombok.Data;

import java.util.HashSet;
import java.util.Set;

@Data
public class CatPlayerState {

    private Set<String> owned = new HashSet<>();
    private String equippedId;

    public CatPlayerState copy() {
        CatPlayerState copy = new CatPlayerState();
        copy.setOwned(owned == null ? new HashSet<>() : new HashSet<>(owned));
        copy.setEquippedId(equippedId != null && copy.getOwned().contains(equippedId) ? equippedId : null);
        return copy;
    }
}
