package dev.jhonnik.newyear.abuse.banner;

import dev.jhonnik.newyear.abuse.AbuseBannerData;
import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.util.CooldownUtils;
import dev.matswuuu.simulator.visual.VisualManager;
import dev.matswuuu.simulator.visual.donate.ClickDonateButtonPayload;
import dev.matswuuu.simulator.visual.donate.DonateButton;
import dev.xdark.clientapi.event.input.MousePress;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.math.boundingbox.util.BoundingBoxUtil;
import gg.cristalix.enginex.render.context.type.WorldContext;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

public class AbuseBannerManager implements VisualManager<AbuseBannerData, AbuseBannerElement> {

    private final Map<UUID, AbuseBannerElement> banners = new HashMap<>();

    @Override
    public void init() {
        Enginex.registerEvent(MousePress.class, event -> {
            if (Enginex.getScreen() != null) return;
            if (event.getState()) return;
            if (event.getButton() != 1) return;

            DonateButton hovered = (DonateButton) BoundingBoxUtil.getClosestVisibleElement(banners.values().stream()
                    .map(AbuseBannerElement::getButton)
                    .collect(Collectors.toList()));
            if (hovered == null) return;

            CooldownUtils.execute("abuse-banner-click", () -> MessageService.get()
                    .sendJson(AbuseBannerData.CLICK_CHANNEL, new ClickDonateButtonPayload(hovered.getObjectId())),
                    500, TimeUnit.MILLISECONDS);
        });
    }

    @Override
    public String getType() {
        return AbuseBannerData.TYPE;
    }

    @Override
    public AbuseBannerElement getVisualObject(UUID id) {
        return banners.get(id);
    }

    @Override
    public void add(AbuseBannerData data) {
        AbuseBannerElement banner = new AbuseBannerElement(data.getId());
        banner.apply(data);
        banners.put(data.getId(), banner);
        WorldContext.add(banner);
        WorldContext.add(banner.getButton());
    }

    @Override
    public void remove(AbuseBannerElement banner) {
        banners.remove(banner.getObjectId());
        WorldContext.remove(banner);
        WorldContext.remove(banner.getButton());
    }

    @Override
    public void update(AbuseBannerElement banner, AbuseBannerData data) {
        banner.apply(data);
    }

}
