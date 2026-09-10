package dev.jhonnik.newyear;

import dev.jhonnik.newyear.config.NewYearConfigModule;
import dev.jhonnik.newyear.player.NewYearPlayer;
import dev.jhonnik.newyear.player.NewYearPlayerFactory;
import dev.jhonnik.newyear.player.NewYearPlayerInitializer;
import dev.jhonnik.newyear.player.NewYearPlayerService;
import dev.matswuuu.simulator.SimulatorModule;
import dev.matswuuu.simulator.player.SimulatorPlayerFactory;
import dev.matswuuu.simulator.player.SimulatorPlayerInitializer;
import dev.matswuuu.simulator.player.SimulatorPlayerService;
import lombok.Getter;
import org.bukkit.plugin.Plugin;
import tools.jackson.databind.ObjectMapper;

@Getter
public final class NewYearModule extends SimulatorModule<NewYearConfigModule> {

    public NewYearModule(Plugin plugin,
                         ObjectMapper objectMapper,
                         NewYearConfigModule configModule) {
        super(plugin, objectMapper, configModule);
    }

    @Override
    protected SimulatorPlayerFactory<?> getPlayerFactory() {
        return new NewYearPlayerFactory();
    }

    @Override
    protected SimulatorPlayerService<?> getPlayerService() {
        return new NewYearPlayerService(donateService, configModule.getPlayerConfig());
    }

    @Override
    protected SimulatorPlayerInitializer<?> getPlayerInitializer() {
        return new NewYearPlayerInitializer(
                worldService,
                playerService,
                resourcePackService,
                statService,
                gameObjectService,
                auraService,
                petService,
                perkService,
                eventService,
                settingsService,
                notificationService,
                visualObjectService,
                configModule.getGameResourceConfig(),
                guideService,
                battlePassService
        );
    }

    @Override
    protected void registerBeans() {
        super.registerBeans();

        hudService.<NewYearPlayer>registerDataProvider(
                "money",
                player -> player.requireResource("money").getValue()
        );

        hudService.<NewYearPlayer>registerDataProvider(
                "rebirth",
                player -> player.getRebirth()
        );
    }
}
