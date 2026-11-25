package dev.jhonnik.newyear.santa.roll;

import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.jhonnik.newyear.i18n.NewYearI18n;
import dev.jhonnik.newyear.ui.NewYearMenuTheme;
import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.Bean;
import dev.matswuuu.simulator.player.hud.TopHud;
import dev.xdark.clientapi.event.lifecycle.GameTickPre;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.color.Color;
import gg.cristalix.enginex.color.palette.Palette;
import gg.cristalix.enginex.element.Container;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.event.tick.PreTransformEvent;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;
import gg.cristalix.enginex.render.context.type.Overlay;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public final class SantaRollManager implements Bean {

    private static final int MAX_ACTIVE_ROLLS = 3;

    private static final double WIDTH = 660;
    private static final double ROW_HEIGHT = 120;
    private static final double QUEUE_HEIGHT = 20;

    private static final long RETRY_NANOS = 2_000_000_000L;
    private static final long TIMEOUT_NANOS = 10_000_000_000L;
    private static final long REQUEST_RETENTION_NANOS = 120_000_000_000L;
    private static final long ERROR_DURATION_NANOS = 2_500_000_000L;
    private static final long ROW_EXIT_NANOS = 200_000_000L;
    private static final long ROW_MOVE_NANOS = 450_000_000L;

    private final Container root = new Container()
            .setSize(new V3(WIDTH, QUEUE_HEIGHT))
            .setOriginAndAlign(Relative.TOP)
            .setInteractive(false);

    private final Text queued = new Text()
            .setScale(0.7)
            .setColor(Palette.WHITE_86)
            .setOriginAndAlign(Relative.TOP_RIGHT)
            .setPos(new V3(-8, 0))
            .setInteractive(false)
            .setEnabled(false);

    private final RollSlot[] slots = new RollSlot[MAX_ACTIVE_ROLLS];
    private final Deque<SantaRollPayload> queue = new ArrayDeque<>();

    private final Map<UUID, PendingPickup> requests = new HashMap<>();
    private final Map<UUID, UUID> pendingDrops = new HashMap<>();
    private final Set<UUID> acceptedDrops = new HashSet<>();

    private TopHud topHud;
    private boolean attached;

    public SantaRollManager(NewYearMenuTheme menuTheme) {
        menuTheme.watchRoot(root);
        root.setSkipRenderWhenDebugInfoOpen(true);
        root.setSkipRenderWhenPlayerListOpen(true);
        root.addChild(queued);

        root.registerEvent(
                PreTransformEvent.class,
                event -> {
                    updateRootSize(System.nanoTime());
                    updateScale();
                }
        );
    }

    @Override
    public void init() {
        MessageService.registerListener(
                SantaRollPayload.class,
                SantaRollPayload.CHANNEL,
                payload -> Enginex.getMinecraft().execute(
                        () -> handlePayload(payload)
                )
        );

        Enginex.registerEvent(GameTickPre.class, event -> tick());
    }

    public void attach(TopHud topHud) {
        if (this.topHud != topHud) {
            detachHud();
            this.topHud = topHud;
        }

        startNext();
    }

    public boolean isBusy() {
        return hasActiveRolls() || !queue.isEmpty() || !pendingDrops.isEmpty();
    }

    public void requestPickup(UUID dropId) {
        if (dropId == null
                || pendingDrops.containsKey(dropId)
                || acceptedDrops.contains(dropId)
                || Enginex.getScreen() != null
                || Enginex.getMinecraft().getPlayer() == null) {
            return;
        }

        UUID requestId = UUID.randomUUID();

        PendingPickup pending = new PendingPickup(new PickupSantaDropRequest(requestId, dropId), System.nanoTime());

        requests.put(requestId, pending);
        pendingDrops.put(dropId, requestId);

        send(pending);
    }

    private void send(PendingPickup pending) {
        if (!pending.active) {
            return;
        }

        pending.lastSentAt = System.nanoTime();

        try {
            MessageService.get().sendJson(
                    PickupSantaDropRequest.CHANNEL,
                    pending.request
            );
        } catch (RuntimeException exception) {
            fail(pending, NewYearI18n.COMMON_REQUEST_FAILED);
        }
    }

    private void handlePayload(SantaRollPayload payload) {
        if (payload == null
                || payload.getDropId() == null
                || Enginex.getMinecraft().getPlayer() == null) {
            return;
        }

        PendingPickup pending = requests.get(payload.getRequestId());

        boolean automatic = payload.getRequestId() == null;
        if (!automatic && (pending == null || !pending.request.getDropId().equals(payload.getDropId()))) {
            return;
        }

        boolean wasActive = pending != null && pending.active;
        if (pending != null) {
            complete(pending);
        }

        if (acceptedDrops.contains(payload.getDropId())) {
            return;
        }

        if (payload.getError() != null) {
            if (wasActive) {
                enqueue(payload);
            }

            return;
        }

        if (!isValidResult(payload)) {
            if (wasActive) {
                enqueue(errorPayload(
                        pending,
                        NewYearI18n.SANTA_SANTA_ROLL_MANAGER_RESULT_FAILED
                ));
            }

            return;
        }

        acceptedDrops.add(payload.getDropId());

        UUID anotherRequestId = pendingDrops.get(payload.getDropId());

        if (anotherRequestId != null) {
            PendingPickup another = requests.get(anotherRequestId);

            if (another != null) {
                complete(another);
            }
        }

        enqueue(payload);
    }

    private void complete(PendingPickup pending) {
        pending.active = false;

        pendingDrops.remove(pending.request.getDropId(), pending.request.getRequestId());
    }

    private void fail(PendingPickup pending, String message) {
        if (!pending.active) {
            return;
        }

        complete(pending);
        enqueue(errorPayload(pending, message));
    }

    private static SantaRollPayload errorPayload(PendingPickup pending, String message) {
        return new SantaRollPayload(
                pending.request.getRequestId(),
                pending.request.getDropId(),
                null,
                0,
                0,
                Collections.emptyList(),
                null,
                message
        );
    }

    private void enqueue(SantaRollPayload payload) {
        queue.addLast(payload);
        startNext();
    }

    private static boolean isValidResult(SantaRollPayload payload) {
        if (payload.getEntries() == null || payload.getEntries().isEmpty() || payload.getWinnerId() == null) {
            return false;
        }

        boolean winnerFound = false;
        Set<String> ids = new HashSet<>();

        for (SantaRollEntry entry : payload.getEntries()) {
            if (entry == null
                    || entry.getId() == null
                    || !ids.add(entry.getId())
                    || entry.getWeight() <= 0
                    || entry.getParts() == null
                    || entry.getParts().isEmpty()) {
                return false;
            }

            for (SantaRollEntry.Part part : entry.getParts()) {
                if (part == null) {
                    return false;
                }
            }

            if (entry.getId().equals(payload.getWinnerId())) {
                winnerFound = true;
            }
        }

        return winnerFound;
    }

    private void startNext() {
        if (topHud == null) {
            return;
        }

        compactSlots();
        long now = System.nanoTime();
        boolean moving = false;
        for (int index = 0; index < slots.length; index++) {
            RollSlot slot = slots[index];
            if (slot != null && slot.payload != null) {
                moving |= slot.moveTo(rowY(index), now);
            }
        }

        for (int index = 0; !moving && index < slots.length && !queue.isEmpty(); index++) {
            RollSlot slot = slots[index];

            if (slot != null && slot.payload != null) {
                continue;
            }

            if (slot == null) {
                slot = new RollSlot();
                slots[index] = slot;
                root.addChild(slot.container);
            }

            slot.placeAt(rowY(index));
            start(slot, queue.removeFirst());
        }

        updateQueueCount();
        updateRootSize(now);

        if (hasActiveRolls()) {
            attachHud();
        } else {
            detachHud();
        }
    }

    private void compactSlots() {
        int next = 0;

        for (int index = 0; index < slots.length; index++) {
            RollSlot slot = slots[index];

            if (slot == null || slot.payload == null) {
                continue;
            }

            if (index != next) {
                RollSlot free = slots[next];

                slots[next] = slot;
                slots[index] = free;
            }

            next++;
        }
    }

    private void start(RollSlot slot, SantaRollPayload payload) {
        slot.payload = payload;
        slot.container.setEnabled(true);

        if (payload.getError() != null) {
            slot.hud.showError(payload.getError());

            slot.resultShown = true;
            slot.resultAt = 0;
            slot.hideAt = System.nanoTime() + ERROR_DURATION_NANOS;
            return;
        }

        long durationMillis = clamp(
                payload.getDurationMillis(),
                100,
                60_000
        );

        long resultDurationMillis = clamp(
                payload.getResultDurationMillis(),
                100,
                30_000
        );

        slot.hud.showRoll(payload, durationMillis);

        long now = System.nanoTime();

        slot.resultShown = false;
        slot.resultAt = now + durationMillis * 1_000_000L;
        slot.hideAt = slot.resultAt + resultDurationMillis * 1_000_000L;
    }

    private void tick() {
        if (Enginex.getMinecraft().getPlayer() == null) {
            resetSession();
            return;
        }

        SantaRollHud.updateSpinSound();

        long now = System.nanoTime();

        for (PendingPickup pending : new ArrayList<>(requests.values())) {
            if (!pending.active) {
                continue;
            }

            if (now - pending.createdAt >= TIMEOUT_NANOS) {
                fail(pending, NewYearI18n.SANTA_SANTA_ROLL_MANAGER_NO_RESPONSE);

            } else if (now - pending.lastSentAt >= RETRY_NANOS) {
                send(pending);
            }
        }

        Iterator<PendingPickup> iterator = requests.values().iterator();

        while (iterator.hasNext()) {
            PendingPickup pending = iterator.next();

            if (!pending.active && now - pending.createdAt >= REQUEST_RETENTION_NANOS) {
                iterator.remove();
            }
        }

        now = System.nanoTime();

        for (RollSlot slot : slots) {
            if (slot == null || slot.payload == null) {
                continue;
            }

            if (!slot.resultShown && now >= slot.resultAt) {
                slot.resultShown = true;
                slot.hud.showResult();
            }

            if (now - slot.hideAt >= ROW_EXIT_NANOS) {
                slot.reset();
            }
        }

        startNext();
    }

    private boolean hasActiveRolls() {
        for (RollSlot slot : slots) {
            if (slot != null && slot.payload != null) {
                return true;
            }
        }

        return false;
    }

    private void updateQueueCount() {
        int count = 0;

        for (SantaRollPayload payload : queue) {
            if (payload.getError() == null) {
                count++;
            }
        }

        queued.setValue(count > 0 ? SimulatorI18n.of(NewYearI18n.SANTA_SANTA_ROLL_MANAGER_QUEUED, count) : "");
        queued.setEnabled(count > 0);
    }

    private static double rowY(int index) {
        return QUEUE_HEIGHT + index * ROW_HEIGHT;
    }

    private void updateRootSize(long now) {
        double height = QUEUE_HEIGHT;
        for (RollSlot slot : slots) {
            if (slot == null || slot.payload == null) {
                continue;
            }

            double y = slot.yAt(now);
            double exit = Math.max(0, Math.min(1, (now - slot.hideAt) / (double) ROW_EXIT_NANOS));
            slot.container.setPos(new V3(0, y));
            slot.container.setAlpha(1 - exit);
            height = Math.max(height, y + ROW_HEIGHT);
        }

        root.setSize(new V3(WIDTH, height));
    }

    private void updateScale() {
        if (topHud == null || !hasActiveRolls()) {
            return;
        }

        double screenWidth = Overlay.get().getSizeX();
        double screenHeight = Overlay.get().getSizeY();

        if (screenWidth <= 0 || screenHeight <= 0) {
            return;
        }

        double otherHudHeight = Math.max(0, topHud.getSizeY() - root.getScaledSizeY());

        double availableWidth = Math.max(1, screenWidth - 32);

        double availableHeight = Math.max(1, screenHeight - topHud.getPosY() - otherHudHeight - 72);

        double scale = Math.min(1, Math.min(availableWidth / WIDTH, availableHeight / Math.max(1, root.getSizeY())));

        root.setScale(scale);
    }

    private void attachHud() {
        if (topHud != null && !attached) {
            topHud.addChild(root);
            attached = true;
        }
    }

    private void detachHud() {
        if (topHud != null && attached) {
            topHud.removeChild(root);
        }

        attached = false;
    }

    private void resetSession() {
        queue.clear();
        requests.clear();
        pendingDrops.clear();
        acceptedDrops.clear();

        for (RollSlot slot : slots) {
            if (slot != null) {
                slot.reset();
            }
        }

        queued.setValue("");
        queued.setEnabled(false);

        root.setScale(1);
        updateRootSize(System.nanoTime());
        detachHud();
    }

    private static long clamp(long value, long minimum, long maximum) {
        return Math.max(minimum, Math.min(maximum, value));
    }

    @Override
    public void destroy() {
        resetSession();
    }

    private static final class RollSlot {

        private final SantaRollHud hud = new SantaRollHud();

        private final Container container;

        private SantaRollPayload payload;
        private long resultAt;
        private long hideAt;
        private boolean resultShown;
        private double fromY;
        private double targetY;
        private long moveStartedAt;

        private RollSlot() {
            hud.setScale(1);

            container = new Container()
                    .setSize(new V3(WIDTH, ROW_HEIGHT))
                    .setInteractive(false)
                    .setEnabled(false);

            container.addChild(hud);
        }

        private void placeAt(double y) {
            fromY = y;
            targetY = y;
            moveStartedAt = 0;
        }

        private boolean moveTo(double y, long now) {
            if (targetY != y) {
                fromY = yAt(now);
                targetY = y;
                moveStartedAt = now;
            }
            return moveStartedAt != 0 && now - moveStartedAt < ROW_MOVE_NANOS;
        }

        private double yAt(long now) {
            if (moveStartedAt == 0 || now - moveStartedAt >= ROW_MOVE_NANOS) {
                return targetY;
            }
            double progress = (now - moveStartedAt) / (double) ROW_MOVE_NANOS;
            double eased = progress * progress * (3 - 2 * progress);
            return fromY + (targetY - fromY) * eased;
        }

        private void reset() {
            payload = null;
            resultAt = 0;
            hideAt = 0;
            resultShown = false;

            hud.reset();
            container.setEnabled(false);
        }
    }

    private static final class PendingPickup {

        private final PickupSantaDropRequest request;
        private final long createdAt;

        private long lastSentAt;
        private boolean active = true;

        private PendingPickup(PickupSantaDropRequest request, long createdAt) {
            this.request = request;
            this.createdAt = createdAt;
        }
    }
}
