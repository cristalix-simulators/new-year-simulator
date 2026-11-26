package dev.jhonnik.newyear.gift.delivery.config;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.Valid;
import dev.jhonnik.newyear.gift.sleigh.config.SleighConfig;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

@Data
@JsonIgnoreProperties({"throwing", "orders"})
public class GiftDeliveryConfig {

    @Valid @NotNull
    private SleighConfig sleigh = new SleighConfig();

    @NotEmpty
    private List<@NotNull @Valid ChimneyDefinition> chimneys;
}
