package dev.jhonnik.newyear.eventchest.config;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * The keys of the event chest and their shards.
 */
@Data
public class EventChestConfig {

    @NotBlank
    private String keyResource;
    @NotBlank
    private String shardResource;
    @Min(2)
    private int shardsPerKey = 10;

}
