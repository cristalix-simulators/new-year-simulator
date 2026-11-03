package dev.jhonnik.newyear.artifact;

import dev.matswuuu.simulator.game.IdentifiableGameObject;
import dev.matswuuu.simulator.rare.HasRarity;
import dev.matswuuu.simulator.rare.Rarity;
import dev.matswuuu.simulator.stat.HasStats;
import dev.matswuuu.simulator.stat.Stat;
import dev.matswuuu.simulator.visual.display.Display;
import lombok.Data;

import java.util.*;

@Data
public class Artifact implements IdentifiableGameObject, HasRarity, HasStats {

    public static final String TYPE = "artifact";
    public static final String SECTION = TYPE;
    public static final String DROP_UPGRADE = "artifact-drop";

    private UUID id;
    private String name;
    private String displayName;
    private String description;
    private Rarity rarity;
    private Display display;
    private Set<Stat> rawStats = new LinkedHashSet<>();
    private boolean selected;
    private boolean locked;

    @Override
    public String getDisplayNameColor() {
        return HasRarity.super.getDisplayNameColor();
    }

    @Override
    public Collection<Stat> getStats() {
        return Collections.unmodifiableSet(rawStats);
    }

    @Override
    public List<String> getExtraDescription() {
        List<String> result = new ArrayList<>(HasRarity.super.getExtraDescription());
        result.addAll(getDisplayStats());
        return result;
    }
}
