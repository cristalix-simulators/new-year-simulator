package dev.jhonnik.newyear.recycler.config;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class RecyclerStationConfig {

    @NotBlank
    private String platePoint;

    @NotBlank
    private String title;

    @NotBlank
    private String plateLabel;

    @NotNull
    @Size(min = 3, max = 3)
    private double[] plateSize;

    @DecimalMin(value = "0.0", inclusive = false)
    private double plateHitboxHeight = 1.0;

    @DecimalMin("0.0")
    private double labelYOffset = 1.5;

    @NotBlank
    private String barPoint;

    @NotNull
    @Size(min = 2, max = 2)
    private double[] barSize;
}
