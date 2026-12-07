package dev.jhonnik.newyear.patron.config;

import dev.matswuuu.simulator.rare.Rarity;
import dev.matswuuu.simulator.stat.Stat;
import dev.matswuuu.simulator.visual.display.model.ModelDisplay;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import lombok.Data;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Data
public class PatronConfig {

    /**
     * Resources of the inventory that hold the summon keys and their fragments.
     */
    @NotBlank
    private String keyResource;
    @NotBlank
    private String fragmentResource;

    @Min(1)
    private int fragmentsPerKey = 10;

    @Min(1000)
    @Max(30000)
    private long rollMillis = 3500;

    private boolean secondSlotRequiresQuest;

    /**
     * The perk a quest unlocks the second slot with.
     */
    @NotBlank
    private String questSlotPerk = "patron-quest-slot";

    @NotBlank
    private String donateSlotProduct = "patron-slot";

    @NotEmpty
    private Map<@NotBlank String, @NotNull @Valid Definition> patrons = new LinkedHashMap<>();

    @NotNull
    private List<@NotNull @Valid Podium> podiums = new ArrayList<>();

    @NotNull
    @Size(min = 3, max = 3)
    private List<@NotNull @Valid ModelDisplay> emptyPodiumDisplays = new ArrayList<>();

    @Data
    public static class Definition {

        @NotBlank
        private String displayName;

        @NotNull
        private Rarity rarity;

        @DecimalMin(value = "0", inclusive = false)
        private double weight = 1;

        @Valid
        @NotNull
        private ModelDisplay display;

        @NotEmpty
        private List<@NotNull @Valid Stat> stats = new ArrayList<>();
    }

    @Data
    public static class Podium {

        @NotBlank
        private String worldId;

        @Min(0)
        @Max(2)
        private int slot;

        @NotBlank
        private String point;
    }
}
