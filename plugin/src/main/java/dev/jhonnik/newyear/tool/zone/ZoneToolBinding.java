package dev.jhonnik.newyear.tool.zone;

import dev.jhonnik.newyear.tool.zone.config.ZoneToolConfig;
import dev.matswuuu.config.ConfigSupplier;

public record ZoneToolBinding(
        ConfigSupplier<? extends ZoneToolConfig> config
) {

    public String getZone() {
        return config.get().getZone();
    }

    public String getToolCategory() {
        return config.get().getToolCategory();
    }
}
