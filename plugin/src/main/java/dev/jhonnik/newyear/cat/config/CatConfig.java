package dev.jhonnik.newyear.cat.config;

import dev.jhonnik.newyear.cat.CatPayload;
import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

@Data
public class CatConfig {

    private boolean enabled = true;

    @Valid
    @NotNull
    private Map<@NotBlank String, @NotNull @Valid CatDefinition> cats = new LinkedHashMap<>();

    @AssertTrue(message = "Cat donation product ids must be unique")
    public boolean isProductIdsUnique() {
        if (cats == null) return true;

        Set<String> products = new HashSet<>();

        for (CatDefinition cat : cats.values()) {
            if (cat != null && cat.getSource() == CatPayload.Source.DONATE
                    && cat.getProductId() != null
                    && !products.add(cat.getProductId())) {
                return false;
            }
        }

        return true;
    }
}