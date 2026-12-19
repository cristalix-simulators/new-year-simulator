package dev.jhonnik.newyear.event.common;

import gg.cristalix.enginex.element.layout.type.VerticalLayout;
import gg.cristalix.enginex.math.V3;

import java.util.ArrayList;
import java.util.List;

/**
 * Messages one under another, the newest at the bottom. When there are too many, the oldest one goes away early.
 */
final class NoticeColumn {

    private final VerticalLayout element = new VerticalLayout()
            .setSpacing(ArenaElements.ROW_GAP);
    private final List<Notice> notices = new ArrayList<>();
    private final int limit;
    private final double maxWidth;
    private final V3 from;

    /**
     * @param side the edge the messages stand at, or the middle
     * @param from where a new message slides from, relative to its place
     */
    NoticeColumn(int limit, double maxWidth, V3 side, V3 from) {
        this.limit = limit;
        this.maxWidth = maxWidth;
        element.setChildOrigin(side);
        this.from = from;
    }

    VerticalLayout getElement() {
        return element;
    }

    /**
     * @param text  already translated
     * @param style one of the styles of {@link dev.jhonnik.newyear.event.arena.ArenaPayload}
     */
    void post(String text, String style, long millis) {
        Notice notice = new Notice(text, style, millis, maxWidth, from);
        notices.add(notice);
        element.addChild(notice.getElement());
        int staying = 0;
        for (int index = notices.size() - 1; index >= 0; index--) {
            if (!notices.get(index).isLeaving() && ++staying > limit) {
                leave(notices.get(index));
            }
        }
    }

    void tick() {
        long now = System.currentTimeMillis();
        for (Notice notice : new ArrayList<>(notices)) {
            notice.tick(now);
            if (!notice.isLeaving() && notice.isOver(now)) {
                leave(notice);
            }
        }
    }

    private void leave(Notice notice) {
        notice.leave(() -> {
            if (notices.remove(notice)) {
                element.removeChild(notice.getElement());
            }
        });
    }

}
