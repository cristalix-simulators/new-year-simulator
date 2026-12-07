package dev.jhonnik.newyear.abuse.banner;

import dev.jhonnik.newyear.abuse.AbuseBannerData;
import dev.jhonnik.newyear.abuse.config.AbuseBannerConfig;
import dev.matswuuu.simulator.util.MessageUtils;
import dev.matswuuu.simulator.visual.RotatableWorldObject;
import dev.matswuuu.simulator.visual.VisualObjectData;
import dev.matswuuu.simulator.visual.VisualViewer;
import dev.matswuuu.simulator.visual.WorldVisualObject;
import lombok.Setter;
import org.bukkit.Location;

import java.util.function.ToDoubleFunction;

public final class AbuseBanner extends WorldVisualObject implements RotatableWorldObject {

    private final AbuseBannerConfig config;
    private final ToDoubleFunction<VisualViewer> discountProvider;

    private double[] pos;
    private double[] rotation;

    private boolean running;
    private String caption;
    private String title;
    private String expiredCaption;
    private String expiredTitle;
    /**
     * When the timer is over, 0 means there is no timer.
     */
    @Setter
    private long endTime;

    AbuseBanner(Location location, AbuseBannerConfig config, ToDoubleFunction<VisualViewer> discountProvider) {
        super(location);
        this.config = config;
        this.discountProvider = discountProvider;
        setLocationAndRotation(location);
    }

    /**
     * What the banner says while the timer runs and after it is over, every line may be {@code null}.
     */
    void setLines(boolean running, String caption, String title, String expiredCaption, String expiredTitle) {
        this.running = running;
        this.caption = caption;
        this.title = title;
        this.expiredCaption = expiredCaption;
        this.expiredTitle = expiredTitle;
    }

    @Override
    public VisualObjectData serialize(VisualViewer visualViewer) {
        AbuseBannerData data = new AbuseBannerData();
        data.setId(getId());
        data.setKey(getKey());
        data.setPos(pos);
        data.setRotation(rotation);
        data.setDisplay(config.getDisplay());
        data.setRunning(running);
        data.setCaption(caption);
        data.setTitle(title);
        data.setExpiredCaption(expiredCaption);
        data.setExpiredTitle(expiredTitle);
        data.setRemainingMillis(Math.max(0, endTime - System.currentTimeMillis()));
        data.setPrice(config.getPrice());
        data.setDiscount(discountProvider.applyAsDouble(visualViewer));
        return data;
    }

    @Override
    public void setLocation(Location location) {
        super.setLocation(location);
        this.pos = MessageUtils.toArray(location);
    }

    @Override
    public void setRotation(double[] rotation) {
        this.rotation = rotation;
    }

}
