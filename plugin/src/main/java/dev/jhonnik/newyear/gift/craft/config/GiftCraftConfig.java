package dev.jhonnik.newyear.gift.craft.config;

import dev.jhonnik.newyear.gift.GiftWrapping;
import dev.jhonnik.newyear.gift.craft.GiftAssemblySettings;
import dev.matswuuu.simulator.rare.Rarity;
import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

@Data
public class GiftCraftConfig {

    @NotBlank
    private String assetBaseUrl;

    private Map<Rarity, String> wrappingSpritesheets;

    private Map<GiftWrapping, String> wrappingStyles = new EnumMap<>(GiftWrapping.class);

    @Valid
    private GiftCraftFramesConfig wrappingFrames = new GiftCraftFramesConfig();

    @Valid
    private List<GiftCraftStationDefinition> stations;

    @NotNull
    private GiftAssemblySettings assembly = new GiftAssemblySettings();

    @AssertTrue(message = "Invalid gift assembly settings")
    public boolean isAssemblyValid() {
        GiftAssemblySettings s = assembly;
        if (s == null) {
            return false;
        }
        double[] values = {
            s.getPressureRise(), s.getPressureFall(), s.getPressureMin(), s.getPressureMax(),
                s.getPressureOverload(), s.getPressureWorkSeconds(), s.getStampMin(), s.getStampMax(),
            s.getStampPeriodSeconds(), s.getTwistTurns(), s.getAlignTolerance(), s.getModelScale()
        };
        for (double value : values) if (!Double.isFinite(value) || value <= 0) {
            return false;
        }
        return s.getPressureMin() < s.getPressureMax() && s.getPressureMax() < s.getPressureOverload()
                && s.getPressureOverload() <= 100 && s.getStampMin() < s.getStampMax() && s.getStampMax() < 100
                && Double.isFinite(s.getPitch()) && Math.abs(s.getPitch()) >= 5 && Math.abs(s.getPitch()) <= 80
                && Double.isFinite(s.getYaw())
                && s.getTableModel() != null && !s.getTableModel().isBlank()
                && s.getPressModel() != null && !s.getPressModel().isBlank()
                && Arrays.stream(GiftWrapping.assemblyTypes()).allMatch(w -> s.model(w) != null && !s.model(w).isBlank());
    }
}
