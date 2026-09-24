package dev.jhonnik.newyear.gift.storage.config;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.List;

@Data
public class GiftStorageConfig {

    @Valid
    @NotEmpty
    private List<GiftStorageDefinition> storages;
}