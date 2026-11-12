package dev.jhonnik.newyear.elf.config;

import dev.matswuuu.simulator.visual.display.model.ModelDisplay;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class ElfSlotConfig {

    @Min(0)
    private int mapX;

    @Min(0)
    private int mapY;

    @NotBlank
    private String slotTexturePath;

    @Valid
    @NotNull
    private ModelDisplay modelDisplay;

    @NotBlank
    private String spawnPoint;

    private double spawnOffsetX;
    private double spawnOffsetZ;

    @AssertTrue(message = "Elf spawn offsets must be finite")
    public boolean isSpawnOffsetValid() {
        return Double.isFinite(spawnOffsetX) && Double.isFinite(spawnOffsetZ);
    }
}
