package dev.jhonnik.newyear.abuse;

import dev.jhonnik.newyear.abuse.config.AbuseConfig;
import dev.jhonnik.newyear.abuse.listener.AbuseListener;
import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.AppModule;
import lombok.Getter;
import org.bukkit.Bukkit;
import org.bukkit.event.HandlerList;
import org.bukkit.plugin.Plugin;
import ru.cristalix.core.CoreApi;

/**
 * Optional module: a simulator opts in by registering it and supplying a {@link AbuseConfig}.
 * Without the abuse service running on the network every request simply fails and
 * {@link AbuseClientService#getMultiplier(String)} stays {@code 1.0}.
 */
public final class AbuseModule implements AppModule {

    private final Plugin plugin;

    @Getter
    private final AbuseClientService service;
    private final AbuseListener listener;
    private final AbuseDisplayService displayService;

    public AbuseModule(Plugin plugin, ConfigSupplier<AbuseConfig> config) {
        this.plugin = plugin;

        AbuseDisplayService displayService = new AbuseDisplayService(config);
        this.service = new AbuseClientService(config, displayService, CoreApi.get().getSocketClient());
        this.displayService = displayService;
        this.listener = new AbuseListener(displayService);
    }

    @Override
    public void init() {
        Bukkit.getPluginManager().registerEvents(listener, plugin);
        service.init();
    }

    @Override
    public void destroy() {
        HandlerList.unregisterAll(listener);
        service.destroy();
    }

}
