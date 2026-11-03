package dev.jhonnik.newyear.artifact.config;

import dev.jhonnik.newyear.artifact.Artifact;
import dev.matswuuu.simulator.game.GameObjectDefinition;
import dev.matswuuu.simulator.rare.HasRarityDefinition;
import dev.matswuuu.simulator.rare.Rarity;
import dev.matswuuu.simulator.visual.display.Display;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

@Data
public class ArtifactDefinition implements GameObjectDefinition<Artifact>, HasRarityDefinition {

    @NotBlank
    private String name;

    @NotBlank
    private String displayName;

    @NotBlank
    private String description;

    @NotNull
    private Rarity rarity;

    @Valid
    @NotNull
    private Display display;

    @Override
    public List<String> getExtraDescription() {
        return GameObjectDefinition.super.getExtraDescription();
    }
}
