package dev.jhonnik.newyear.gift.delivery.config;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

@Data
public class GiftDeliveryConfig {

    @Valid
    @NotEmpty
    private List<@NotNull ChimneyDefinition> chimneys;

    @Valid
    @NotNull
    private GiftThrowDefinition throwing = new GiftThrowDefinition();

    @Valid
    @NotNull
    private GiftOrderDefinition orders = new GiftOrderDefinition();
}
