package dev.jhonnik.newyear.resource;

import dev.jhonnik.newyear.NewYearTexture;
import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.Bean;
import dev.matswuuu.simulator.SimulatorTexture;
import dev.matswuuu.simulator.element.CompoundDisplay;
import dev.matswuuu.simulator.game.resource.GameResource;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.player.hud.MainHud;
import dev.matswuuu.simulator.visual.display.Display;
import dev.matswuuu.simulator.visual.display.item.ItemDisplay;
import dev.matswuuu.simulator.visual.display.model.ModelDisplay;
import dev.xdark.clientapi.event.render.RenderTickPre;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.element.AbstractElement;
import gg.cristalix.enginex.element.Container;
import gg.cristalix.enginex.element.Image;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.button.Button;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

public final class ResourcePickupHud implements Bean {

    private static final double PICKUP_SIZE = 48;
    private static final double MODEL_DISPLAY_SIZE = 72;
    private static final double ITEM_DISPLAY_SIZE = 40;
    private static final double DEFAULT_DISPLAY_SIZE = 54;

    private final Container layer = new Container().setSize(new V3(52, 52)).setInteractive(false);
    private final List<Pickup> pickups = new ArrayList<>();
    private AbstractElement<?> anchor;
    private Object world;
    private boolean active;

    public void attach(MainHud mainHud) {
        if (anchor != null) {
            anchor.removeChild(layer);
        }
        anchor = findInventoryButton(mainHud);
        if (anchor != null) {
            anchor.addChild(layer);
        }
    }

    private AbstractElement<?> findInventoryButton(AbstractElement<?> element) {
        if (element instanceof Button) {
            for (AbstractElement<?> child : element.getChildren()) {
                if (child instanceof Image && matchesInventoryTexture((Image) child)) {
                    return element;
                }
            }
        }
        for (AbstractElement<?> child : element.getChildren()) {
            AbstractElement<?> found = findInventoryButton(child);
            if (found != null) {
                return found;
            }
        }
        return null;
    }

    private boolean matchesInventoryTexture(Image image) {
        String inventoryPath = SimulatorTexture.INVENTORY_BIND.toString();
        String imagePath = image.getTexture();
        return inventoryPath.equals(imagePath);
    }

    @Override
    public void init() {
        active = true;
        MessageService.registerListener(ResourcePickupPayload.class, ResourcePickupPayload.CHANNEL,
                payload -> Enginex.getMinecraft().execute(() -> accept(payload)));
        Enginex.registerEvent(RenderTickPre.class, event -> render());
    }

    private boolean checkWorld() {
        Object current = Enginex.getMinecraft().getWorld();
        if (world != current) {
            layer.clearChildren();
            pickups.clear();
            world = current;
        }
        return current != null;
    }

    private void accept(ResourcePickupPayload payload) {
        if (!active || !checkWorld() || anchor == null || payload == null
                || payload.getItem() == null || payload.getKey() == null || payload.getAmount() <= 0) {
                    return;
            }

        long now = System.nanoTime();
        for (Pickup pickup : pickups) {
            if (pickup.key.equals(payload.getKey()) && !pickup.flying(now)) {
                pickup.add(payload);
                return;
            }
        }
        if (pickups.size() == 12) {
            layer.removeChild(pickups.remove(0).visual);
        }
        Pickup pickup = new Pickup(payload, now);
        pickups.add(pickup);
        layer.addChild(pickup.visual);
    }

    private void render() {
        if (!active || !checkWorld()) {
            return;
        }
        long now = System.nanoTime();
        for (Iterator<Pickup> iterator = pickups.iterator(); iterator.hasNext(); ) {
            Pickup pickup = iterator.next();
            double flight = Math.max(0, (now - pickup.flyAt()) / pickup.flightNanos);
            if (flight >= 1) {
                layer.removeChild(pickup.visual);
                iterator.remove();
                continue;
            }

            double t = flight * flight;
            double remaining = 1 - t;
            double appear = Math.min(1, (now - pickup.startedAt) / 140_000_000.0);
            pickup.visual.setPos(new V3(
                    remaining * remaining * pickup.startX + 2 * remaining * t * pickup.controlX + t * t * 26,
                    remaining * remaining * pickup.startY + 2 * remaining * t * pickup.controlY + t * t * 26
            ));
            double shrink = Math.max(0, (flight - 0.55) / 0.45);
            double scale = (0.65 + 0.35 * appear) * (1 - shrink * 0.85);
            pickup.visual.setScale(scale);
            pickup.visual.setAlpha(appear * Math.min(1, (1 - flight) / 0.15));

            pickup.count.setScale(1 / Math.max(0.55, scale));
        }
    }

    @Override
    public void destroy() {
        active = false;
        layer.clearChildren();
        pickups.clear();
        if (anchor != null) {
            anchor.removeChild(layer);
        }
    }

    private static final class Pickup {
        private final String key;
        private final long startedAt;
        private final double startX;
        private final double startY;
        private final double controlX;
        private final double controlY;
        private final double flightNanos;
        private long amount;
        private BigNumber resourceAmount = BigNumber.ZERO;
        private final Container visual = new Container()
                .setSize(new V3(PICKUP_SIZE, PICKUP_SIZE))
                .setOrigin(Relative.CENTER)
                .setInteractive(false);
        private final Text count = new Text().setScale(1.3).setShadow(true)
                .setPos(new V3(32, 38)).setOrigin(Relative.LEFT).setInteractive(false);

        private Pickup(ResourcePickupPayload payload, long now) {
            key = payload.getKey();
            startedAt = now;
            ThreadLocalRandom random = ThreadLocalRandom.current();

            double angle = Math.toRadians(random.nextDouble(210, 330));
            double radius = Math.sqrt(random.nextDouble(62 * 62, 88 * 88));
            double offsetX = Math.cos(angle) * radius;
            double offsetY = Math.sin(angle) * radius;
            double bend = random.nextDouble(-18, 18);
            startX = 26 + offsetX;
            startY = 26 + offsetY;
            controlX = 26 + offsetX * 0.5 - offsetY / radius * bend;
            controlY = 26 + offsetY * 0.5 + offsetX / radius * bend - 18;
            flightNanos = random.nextDouble(520_000_000, 660_000_000);
            Display display = payload.getItem().getDisplay();
            double iconSize = display instanceof ModelDisplay ? MODEL_DISPLAY_SIZE
                    : display instanceof ItemDisplay ? ITEM_DISPLAY_SIZE : DEFAULT_DISPLAY_SIZE;
            double iconOffset = (PICKUP_SIZE - iconSize) / 2;
            CompoundDisplay icon = new CompoundDisplay().setSize(new V3(iconSize, iconSize))
                    .setPos(new V3(iconOffset, iconOffset))
                    .apply(display).setInteractive(false);
            visual.addChild(icon, count);
            add(payload);
            visual.setAlpha(0);
        }

        private void add(ResourcePickupPayload payload) {
            if (payload.getItem() instanceof GameResource) {
                GameResource resource = (GameResource) payload.getItem();
                resourceAmount = resourceAmount.add(resource.getValue());
                count.setValue("\u00a7e+" + resource.formatValue(resourceAmount));
                return;
            }
            amount += payload.getAmount();
            count.setValue("§ex" + amount);
        }

        private long flyAt() {
            return startedAt + 180_000_000L;
        }

        private boolean flying(long now) {
            return now >= flyAt();
        }
    }
}
