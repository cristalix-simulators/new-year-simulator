package dev.jhonnik.newyear.fortune;

import dev.jhonnik.newyear.i18n.NewYearI18n;
import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.Bean;
import dev.jhonnik.newyear.ui.FeatureMenu;
import dev.jhonnik.newyear.ui.OpenFeatureMenuPayload;
import dev.xdark.clientapi.event.lifecycle.GameTickPre;
import gg.cristalix.enginex.Enginex;
import java.util.UUID;

public final class FortuneWheelManager implements Bean {
    private FortuneWheelPage page;
    private FortuneWheelPayload.Request pending;
    private FortuneWheelPayload spinning;
    private long requestedAt;
    private long lastSentAt;
    private long finishAt;

    public void attach() {
        if (page != null) {
            return;
        }
        FeatureMenu screen = new FeatureMenu(NewYearI18n.FORTUNE_FORTUNE_WHEEL_MANAGER_TITLE);
        page = new FortuneWheelPage(screen, this);
        screen.setFloatingContent(page);
        screen.setOnOpen(page::open);
        MessageService.registerListener(OpenFeatureMenuPayload.class, OpenFeatureMenuPayload.CHANNEL,
                payload -> {
                    if ("fortune-wheel".equals(payload.getMenu())) {
                        Enginex.getMinecraft().execute(screen::open);
                    }
                });
    }

    @Override
    public void init() {
        MessageService.registerListener(
                FortuneWheelPayload.class,
                FortuneWheelPayload.CHANNEL,
                payload -> Enginex.getMinecraft().execute(() -> handle(payload))
        );
        Enginex.registerEvent(GameTickPre.class, event -> tick());
    }

    public void refresh(String wheelId) {
        request(wheelId, FortuneWheelPayload.Action.STATE);
    }

    public void spin(String wheelId) {
        request(wheelId, FortuneWheelPayload.Action.SPIN);
    }

    private void request(String wheelId, FortuneWheelPayload.Action action) {
        if (page == null || pending != null || spinning != null) {
            return;
        }
        pending = new FortuneWheelPayload.Request(UUID.randomUUID(), wheelId, action);
        requestedAt = System.nanoTime();
        page.setBusy(true);
        send();
    }

    private void send() {
        lastSentAt = System.nanoTime();
        try {
            MessageService.get().sendJson(FortuneWheelPayload.REQUEST_CHANNEL, pending);
        } catch (RuntimeException exception) {
            pending = null;
            page.showError(NewYearI18n.COMMON_REQUEST_FAILED);
        }
    }

    private void handle(FortuneWheelPayload payload) {
        if (page == null
                || pending == null
                || !pending.getRequestId().equals(payload.getRequestId())
                || !pending.getWheelId().equals(payload.getWheelId())) {
            return;
        }
        pending = null;
        if (!page.getSelected().equals(payload.getWheelId())) {
            page.setBusy(false);
            return;
        }
        if (payload.getError() != null) {
            if (!payload.getSections().isEmpty()) {
                page.apply(payload);
            }
            page.showError(payload.getError());
            return;
        }
        if (payload.getSections().size() < 2) {
            page.showError(NewYearI18n.FORTUNE_FORTUNE_WHEEL_MANAGER_MISCONFIGURED);
            return;
        }
        if (payload.getWinnerId() == null) {
            page.apply(payload);
            page.setBusy(false);
            return;
        }
        spinning = payload;
        page.startSpin(payload);
        finishAt = System.nanoTime() + payload.getDurationMillis() * 1_000_000L;
    }

    private void tick() {
        if (page == null) {
            return;
        }
        if (Enginex.getMinecraft().getPlayer() == null) {
            pending = null;
            spinning = null;
            finishAt = 0;
            page.resetSession();
            return;
        }
        long now = System.nanoTime();
        if (pending != null) {
            if (now - requestedAt >= 15_000_000_000L) {
                pending = null;
                page.showError(NewYearI18n.FORTUNE_FORTUNE_WHEEL_MANAGER_NO_RESPONSE);
            } else if (now - lastSentAt >= 2_000_000_000L) {
                send();
            }
        }
        if (spinning != null && now >= finishAt) {
            FortuneWheelPayload result = spinning;
            spinning = null;
            finishAt = 0;
            page.finishSpin(result);
        }
        page.tick();
    }

    @Override
    public void destroy() {
        pending = null;
        spinning = null;
        if (page != null) {
            page.resetSession();
        }
    }
}
