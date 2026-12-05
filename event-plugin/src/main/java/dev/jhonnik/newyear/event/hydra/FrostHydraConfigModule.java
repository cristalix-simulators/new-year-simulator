package dev.jhonnik.newyear.event.hydra;

import dev.jhonnik.newyear.event.arena.config.NewYearArenaConfigModule;
import dev.jhonnik.newyear.event.hydra.config.FrostHydraConfig;
import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.config.ConfigurationService;
import lombok.Getter;

@Getter
public class FrostHydraConfigModule extends NewYearArenaConfigModule {

    private ConfigSupplier<FrostHydraConfig> frostHydraConfig;

    @Override
    public String getEventId() {
        return frostHydraConfig.get().getEventId();
    }

    @Override
    public String getPath() {
        return "frostHydra";
    }

    @Override
    public void registerConfigs(ConfigurationService service) {
        super.registerConfigs(service);
        frostHydraConfig = service.registerConfig(FrostHydraConfig.class, "newYear.frostHydra");
    }

}
