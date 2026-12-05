package dev.jhonnik.newyear.event.sumo;

import dev.jhonnik.newyear.event.arena.config.NewYearArenaConfigModule;
import dev.jhonnik.newyear.event.sumo.config.SnowSumoConfig;
import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.config.ConfigurationService;
import lombok.Getter;

@Getter
public class SnowSumoConfigModule extends NewYearArenaConfigModule {

    private ConfigSupplier<SnowSumoConfig> snowSumoConfig;

    @Override
    public String getEventId() {
        return snowSumoConfig.get().getEventId();
    }

    @Override
    public String getPath() {
        return "snowSumo";
    }

    @Override
    public void registerConfigs(ConfigurationService service) {
        super.registerConfigs(service);
        snowSumoConfig = service.registerConfig(SnowSumoConfig.class, "newYear.snowSumo");
    }

}
