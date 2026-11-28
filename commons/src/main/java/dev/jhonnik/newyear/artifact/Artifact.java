package dev.jhonnik.newyear.artifact;

import com.google.gson.annotations.SerializedName;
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

    @SerializedName("id")
    private UUID id;
    @SerializedName("name")
    private String name;
    @SerializedName("displayName")
    private String displayName;
    @SerializedName("description")
    private String description;
    @SerializedName("rarity")
    private Rarity rarity;
    @SerializedName("display")
    private Display display;
    @SerializedName("rawStats")
    private Set<Stat> rawStats = new LinkedHashSet<>();
    @SerializedName("selected")
    private boolean selected;
    @SerializedName("locked")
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
