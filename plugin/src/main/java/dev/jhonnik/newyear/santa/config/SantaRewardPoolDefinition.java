package dev.jhonnik.newyear.santa.config;

import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Data
public class SantaRewardPoolDefinition {

    @Valid
    @NotEmpty
    private List<@NotNull @Valid SantaRewardEntryDefinition> entries;

    @AssertTrue(message = "Reward entry ids must be unique within a pool")
    public boolean isEntryIdsUnique() {
        if (entries == null) {
            return true;
        }

        Set<String> ids = new HashSet<>();

        for (SantaRewardEntryDefinition entry : entries) {
            if (entry == null || entry.getId() == null) {
                continue;
            }

            if (!ids.add(entry.getId())) {
                return false;
            }
        }

        return true;
    }
}
