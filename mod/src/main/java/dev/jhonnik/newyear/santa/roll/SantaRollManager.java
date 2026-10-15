package dev.jhonnik.newyear.santa.roll;

import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.Bean;
import dev.matswuuu.simulator.player.hud.TopHud;
import dev.xdark.clientapi.event.lifecycle.GameTickPre;
import gg.cristalix.enginex.Enginex;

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

    private static final long RETRY_NANOS = 2_000_000_000L;
    private static final long TIMEOUT_NANOS = 10_000_000_000L;
    private static final long REQUEST_RETENTION_NANOS = 120_000_000_000L;
    private static final long ERROR_DURATION_NANOS = 2_500_000_000L;

    private final SantaRollHud hud = new SantaRollHud();

    private final Deque<SantaRollPayload> queue = new ArrayDeque<>();

    private final Map<UUID, PendingPickup> requests = new HashMap<>();
    private final Map<UUID, UUID> pendingDrops = new HashMap<>();
    private final Set<UUID> acceptedDrops = new HashSet<>();

    private TopHud topHud;
    private boolean attached;

    private SantaRollPayload current;

    private long resultAt;
    private long hideAt;
    private boolean resultShown;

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
        if (this.topHud == topHud) {
            return;
        }

        detachHud();
        this.topHud = topHud;

        if (current != null) {
            attachHud();
        }

        startNext();
    }

    public boolean isBusy() {
        return current != null || !queue.isEmpty() || !pendingDrops.isEmpty();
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
            fail(pending, "Не удалось отправить запрос");
        }
    }

    private void handlePayload(SantaRollPayload payload) {
        if (payload == null
                || payload.getRequestId() == null
                || payload.getDropId() == null
                || Enginex.getMinecraft().getPlayer() == null) {
            return;
        }

        PendingPickup pending = requests.get(payload.getRequestId());

        if (pending == null || !pending.request.getDropId().equals(payload.getDropId())) {
            return;
        }

        boolean wasActive = pending.active;
        complete(pending);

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
                        "Не удалось отобразить результат подарка"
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
        updateQueueCount();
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
        if (topHud == null || current != null || queue.isEmpty()) {
            return;
        }

        current = queue.removeFirst();
        attachHud();

        long now = System.nanoTime();

        if (current.getError() != null) {
            resultShown = true;
            resultAt = 0;
            hideAt = now + ERROR_DURATION_NANOS;

            hud.showError(current.getError());
        } else {
            long durationMillis = clamp(
                    current.getDurationMillis(),
                    100,
                    60_000
            );

            long resultDurationMillis = clamp(
                    current.getResultDurationMillis(),
                    100,
                    30_000
            );

            resultShown = false;

            hud.showRoll(current, durationMillis);

            resultAt = now + durationMillis * 1_000_000L;
            hideAt = resultAt + resultDurationMillis * 1_000_000L;
        }

        updateQueueCount();
    }

    private void tick() {
        if (Enginex.getMinecraft().getPlayer() == null) {
            resetSession();
            return;
        }

        long now = System.nanoTime();

        for (PendingPickup pending : new ArrayList<>(requests.values())) {
            if (!pending.active) {
                continue;
            }

            if (now - pending.createdAt >= TIMEOUT_NANOS) {
                fail(pending, "Нет ответа сервера. Попробуйте ещё раз");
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

        if (current != null && !resultShown && now >= resultAt) {
            resultShown = true;
            hud.showResult();
        }

        if (current != null && now >= hideAt) {
            current = null;
            resultShown = false;
            resultAt = 0;
            hideAt = 0;

            hud.reset();
            detachHud();
        }

        startNext();
    }

    private void updateQueueCount() {
        int count = 0;

        for (SantaRollPayload payload : queue) {
            if (payload.getError() == null) {
                count++;
            }
        }

        hud.setQueuedCount(count);
    }

    private void attachHud() {
        if (topHud != null && !attached) {
            topHud.addChild(hud);
            attached = true;
        }
    }

    private void detachHud() {
        if (topHud != null && attached) {
            topHud.removeChild(hud);
        }

        attached = false;
    }

    private void resetSession() {
        current = null;
        resultShown = false;
        resultAt = 0;
        hideAt = 0;

        queue.clear();
        requests.clear();
        pendingDrops.clear();
        acceptedDrops.clear();

        hud.reset();
        detachHud();
    }

    private static long clamp(long value, long minimum, long maximum) {
        return Math.max(minimum, Math.min(maximum, value));
    }

    @Override
    public void destroy() {
        resetSession();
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