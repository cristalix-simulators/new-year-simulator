package dev.jhonnik.newyear.event.config;

import dev.jhonnik.newyear.event.hydra.FrostHydraConfigModule;
import dev.jhonnik.newyear.event.race.SleighRaceConfigModule;
import dev.jhonnik.newyear.event.sumo.SnowSumoConfigModule;
import dev.matswuuu.config.ConfigurationService;
import dev.matswuuu.simulator.config.BaseConfigModule;
import dev.matswuuu.simulator.config.ConfigDirectory;
import lombok.Getter;
import tools.jackson.databind.ObjectMapper;

import java.nio.file.Path;
import java.nio.file.PathMatcher;
import java.util.function.Predicate;

/**
 * The configs of the arena realm: the root of the config repository, the event directory, the resource pack and the
 * gift delivery, whose sleigh the race flies. The donate config is read only for the values that the event configs
 * refer to, such as the icon of the roulette item.
 */
@Getter
public final class NewYearEventConfigModule extends BaseConfigModule {

    private final SnowSumoConfigModule snowSumoConfigModule = new SnowSumoConfigModule();
    private final SleighRaceConfigModule sleighRaceConfigModule = new SleighRaceConfigModule();
    private final FrostHydraConfigModule frostHydraConfigModule = new FrostHydraConfigModule();

    public NewYearEventConfigModule(ObjectMapper objectMapper) {
        super(objectMapper);
    }

    @Override
    public Predicate<Path> getConfigFilter() {
        String configDir = ConfigDirectory.require();
        PathMatcher event = ConfigDirectory.matcher(configDir, "event/**");
        PathMatcher resourcePack = ConfigDirectory.matcher(configDir, "resourcePack.yml");
        PathMatcher donate = ConfigDirectory.matcher(configDir, "donate.yml");
        PathMatcher delivery = ConfigDirectory.matcher(configDir, "gift/giftDelivery.yml");
        return path -> ConfigDirectory.rootMatcher().matches(path)
                || event.matches(path)
                || resourcePack.matches(path)
                || donate.matches(path)
                || delivery.matches(path);
    }

    @Override
    protected void registerConfigs(ConfigurationService service) {
        super.registerConfigs(service);
        snowSumoConfigModule.registerConfigs(service);
        sleighRaceConfigModule.registerConfigs(service);
        frostHydraConfigModule.registerConfigs(service);
    }

}
