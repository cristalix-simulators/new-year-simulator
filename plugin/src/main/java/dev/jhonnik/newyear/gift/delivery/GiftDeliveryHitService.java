package dev.jhonnik.newyear.gift.delivery;

import dev.jhonnik.newyear.gift.Gift;
import dev.jhonnik.newyear.gift.delivery.order.GiftOrder;
import dev.jhonnik.newyear.gift.delivery.order.GiftOrderService;
import dev.jhonnik.newyear.player.NewYearPlayer;
import org.bukkit.Location;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public final class GiftDeliveryHitService {

    private final GiftDeliveryService deliveryService;
    private final GiftOrderService orderService;

    public GiftDeliveryHitService(GiftDeliveryService deliveryService, GiftOrderService orderService) {
        this.deliveryService = deliveryService;
        this.orderService = orderService;
    }

    public List<Target> getTargets(NewYearPlayer player) {
        List<Target> targets = new ArrayList<>();

        Chimney normal = deliveryService.getTarget(player);

        if (normal == null) {
            return targets;
        }

        targets.add(new Target(normal, null, null));

        GiftOrder order = orderService.getActive(player);

        if (order != null) {
            Chimney chimney = deliveryService.resolveThrowTarget(
                    player,
                    order.getChimney().id(),
                    order.getId()
            );

            if (chimney != null) {
                targets.add(new Target(chimney, order.getId(), order.getGiftName()));
            }
        }

        return targets;
    }

    public List<GiftThrowTarget> getPreviewTargets(
            NewYearPlayer player,
            Gift gift,
            double hitRadius,
            double perfectRadius
    ) {
        return getTargets(player).stream()
                .filter(target -> target.giftName() == null || target.giftName().equals(gift.getName()))
                .map(target -> {
                    Location location = target.chimney().location();

                    return new GiftThrowTarget(
                            location.getX(),
                            location.getY(),
                            location.getZ(),
                            hitRadius,
                            perfectRadius
                    );
                })
                .toList();
    }

    public Hit findFirstHit(NewYearPlayer player, GiftFlight flight, double fromTicks, double toTicks) {
        Hit first = null;

        for (Target target : getTargets(player)) {
            Location location = target.chimney().location();

            if (!flight.getWorldId().equals(location.getWorld().getUID())) {
                continue;
            }

            double crossing = GiftThrowMath.descendingCrossingTime(
                    flight.getOriginY(),
                    flight.getVelocityY(),
                    flight.getGravity(),
                    location.getY()
            );

            if (!Double.isFinite(crossing) || crossing <= fromTicks || crossing > toTicks) {
                continue;
            }

            double distanceSquared =
                    GiftThrowMath.horizontalDistanceSquared(
                            flight.xAt(crossing),
                            flight.zAt(crossing),
                            location.getX(),
                            location.getZ()
                    );

            if (distanceSquared > flight.getHitRadius() * flight.getHitRadius()) {
                continue;
            }

            if (first == null || crossing < first.ticks()) {
                first = new Hit(
                        target,
                        crossing,
                        distanceSquared <= flight.getPerfectRadius() * flight.getPerfectRadius()
                );
            }
        }

        return first;
    }

    public record Target(
            Chimney chimney,
            UUID orderId,
            String giftName
    ) {
    }

    public record Hit(
            Target target,
            double ticks,
            boolean perfect
    ) {
    }
}