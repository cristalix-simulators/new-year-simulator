package dev.jhonnik.newyear.santa.config;

import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Data
public class SantaEventConfig {

    private boolean enabled = true;

    @Valid
    @NotNull
    private SantaBagConfig bag;

    @Valid
    @NotNull
    private SantaFlightConfig flight;

    @Valid
    @NotNull
    private SantaDropConfig drops;

    @Valid
    @NotNull
    private SantaRollConfig roll;

    @Valid
    @NotEmpty
    private List<@NotNull @Valid SantaLocationDefinition> locations;

    @Valid
    @NotEmpty
    private Map<@NotBlank String, @NotNull @Valid SantaRewardPoolDefinition> rewardPools;

    @AssertTrue(message = "Santa event locations must have unique worldId values")
    public boolean isWorldIdsUnique() {
        if (locations == null) {
            return true;
        }

        Set<String> ids = new HashSet<>();

        for (SantaLocationDefinition location : locations) {
            if (location == null || location.getWorldId() == null) {
                continue;
            }

            if (!ids.add(location.getWorldId())) {
                return false;
            }
        }

        return true;
    }

    @AssertTrue(message = "Santa event locations must reference existing reward pools")
    public boolean isRewardPoolReferencesValid() {
        if (locations == null || rewardPools == null) {
            return true;
        }

        for (SantaLocationDefinition location : locations) {
            if (location == null || location.getRewardPool() == null) {
                continue;
            }

            if (!rewardPools.containsKey(location.getRewardPool())) {
                return false;
            }
        }

        return true;
    }
}
