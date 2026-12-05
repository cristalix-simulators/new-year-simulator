package dev.jhonnik.newyear.event.race;

import dev.jhonnik.newyear.event.arena.config.NewYearArenaConfigModule;
import dev.jhonnik.newyear.event.race.config.RaceConfig;
import dev.jhonnik.newyear.event.race.config.DeliverySleighConfig;
import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.config.ConfigurationService;
import lombok.Getter;

@Getter
public class SleighRaceConfigModule extends NewYearArenaConfigModule {

    private ConfigSupplier<RaceConfig> raceConfig;
    private ConfigSupplier<DeliverySleighConfig> deliveryConfig;

    @Override
    public String getEventId() {
        return raceConfig.get().getEventId();
    }

    @Override
    public String getPath() {
        return "race";
    }

    @Override
    public void registerConfigs(ConfigurationService service) {
        super.registerConfigs(service);
        raceConfig = service.registerConfig(RaceConfig.class, "newYear.race");
        deliveryConfig = service.registerConfig(DeliverySleighConfig.class, "newYear.giftDelivery");
    }

}
