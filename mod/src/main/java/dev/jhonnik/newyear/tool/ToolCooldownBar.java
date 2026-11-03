package dev.jhonnik.newyear.tool;

import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.color.palette.Palette;
import gg.cristalix.enginex.element.carved.ProgressBar;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;

import java.util.concurrent.TimeUnit;

public class ToolCooldownBar extends ProgressBar {

    private static final double WIDTH = 90;
    private static final double HEIGHT = 7;

    private final boolean keepVisibleWhileCooling;
    private long endsAtNanos;
    private long totalMillis;

    public ToolCooldownBar(boolean keepVisibleWhileCooling) {
        this.keepVisibleWhileCooling = keepVisibleWhileCooling;
        setSize(new V3(WIDTH, HEIGHT));
        setPos(new V3(0, 18));
        setOriginAndAlign(Relative.CENTER);
        setInset(0);
        setCarveSize(1);
        setOutline(0);
        setColor(Palette.BLACK_62);
        setEnabled(false);
        getBar().setOriginAndAlign(Relative.TOP_LEFT)
                .setPos(new V3(0, 0, 0))
                .setOutline(0)
                .setColor(Palette.CYAN);
    }

    public void updateState(long totalMillis, long remainingMillis) {
        this.totalMillis = Math.max(0L, totalMillis);
        long remaining = Math.max(0L, Math.min(this.totalMillis, remainingMillis));
        endsAtNanos = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(remaining);
    }

    public void updateVisibility(boolean focused) {
        long remainingNanos = Math.max(0L, endsAtNanos - System.nanoTime());
        if (Enginex.getScreen() != null || totalMillis <= 0
                || Enginex.getGameSettings().getThirdPersonView() != 0
                || (!focused && (!keepVisibleWhileCooling || remainingNanos == 0))) {
            setEnabled(false);
            return;
        }
        double remainingMillis = remainingNanos / 1_000_000.0;
        double progress = Math.max(0.0, 1.0 - Math.min(1.0, remainingMillis / totalMillis));
        setProgressInstant(progress);
        setEnabled(true);
    }
}
