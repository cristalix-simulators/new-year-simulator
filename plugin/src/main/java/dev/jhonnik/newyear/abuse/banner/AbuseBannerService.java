package dev.jhonnik.newyear.abuse.banner;

import dev.jhonnik.newyear.abuse.AbuseClientService;
import dev.jhonnik.newyear.abuse.AbuseSnapshot;
import dev.jhonnik.newyear.abuse.config.AbuseBannerConfig;
import dev.jhonnik.newyear.abuse.config.AbuseConfig;
import dev.jhonnik.newyear.abuse.config.AbuseProperties;
import dev.jhonnik.newyear.i18n.NewYearI18n;
import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.donate.DonateService;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.visual.VisualObjectService;
import dev.matswuuu.simulator.world.SimulatorWorldService;
import dev.matswuuu.wada.WadaAddons;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Keeps the banners of the abuse roulette in the world in step with the abuses. Main thread only.
 */
public final class AbuseBannerService {

    private final ConfigSupplier<AbuseConfig> abuseConfig;
    private final AbuseClientService abuseService;
    private final VisualObjectService visualObjectService;
    private final SimulatorWorldService worldService;
    private final DonateService donateService;

    private final Map<UUID, AbuseBanner> banners = new HashMap<>();

    public AbuseBannerService(ConfigSupplier<AbuseBannerConfig> config,
                              ConfigSupplier<AbuseConfig> abuseConfig,
                              AbuseClientService abuseService,
                              VisualObjectService visualObjectService,
                              SimulatorWorldService worldService,
                              DonateService donateService) {
        this.abuseConfig = abuseConfig;
        this.abuseService = abuseService;
        this.visualObjectService = visualObjectService;
        this.worldService = worldService;
        this.donateService = donateService;

        create(config.get());
        config.onReload(ignored -> shutdown(), this::create);
        abuseService.addStateListener(this::update);
    }

    /**
     * Opens the roulette item in the donate menu.
     */
    public void click(SimulatorPlayer player, UUID bannerId) {
        if (!banners.containsKey(bannerId)) {
            return;
        }
        WadaAddons.get().getMenuManager().getDonateMenu()
                .openItem(abuseConfig.get().getDonateProductId(), player.getPlayer());
    }

    private void create(AbuseBannerConfig config) {
        if (!config.isEnabled() || !abuseConfig.get().isEnabled()) {
            return;
        }

        for (AbuseBannerConfig.Banner definition : config.getBanners()) {
            AbuseBanner banner = new AbuseBanner(worldService.requireLocation(definition.getLocation()), config,
                    viewer -> donateService.getDiscount((SimulatorPlayer) viewer));
            apply(banner, abuseService.getSnapshot());
            banners.put(banner.getId(), banner);
        }
        visualObjectService.addVisualObjects(banners.values());
    }

    public void shutdown() {
        visualObjectService.removeVisualObjects(banners.values());
        banners.clear();
    }

    private void update(AbuseSnapshot snapshot) {
        banners.values().forEach(banner -> apply(banner, snapshot));
        visualObjectService.updateVisualObjects(banners.values());
    }

    private void apply(AbuseBanner banner, AbuseSnapshot snapshot) {
        AbuseProperties running = abuseService.getActive().orElse(null);
        if (running != null) {
            // An arena abuse goes on after its registration, so the lines stay when the timer is over.
            banner.setLines(true, NewYearI18n.ABUSE_BANNER_RUNNING, running.getDisplayName(),
                    NewYearI18n.ABUSE_BANNER_RUNNING, running.getDisplayName());
            banner.setEndTime(snapshot.getEndTime());
            return;
        }

        boolean cooldown = snapshot.getCooldownUntil() > System.currentTimeMillis();
        if (cooldown) {
            banner.setLines(false, NewYearI18n.ABUSE_BANNER_NEXT, null, null, NewYearI18n.ABUSE_BANNER_READY);
        } else {
            banner.setLines(false, null, NewYearI18n.ABUSE_BANNER_READY, null, NewYearI18n.ABUSE_BANNER_READY);
        }
        banner.setEndTime(cooldown ? snapshot.getCooldownUntil() : 0);
    }

}
