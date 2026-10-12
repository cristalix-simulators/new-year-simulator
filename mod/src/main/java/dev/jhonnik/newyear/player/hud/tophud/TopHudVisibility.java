package dev.jhonnik.newyear.player.hud.tophud;

import dev.matswuuu.simulator.player.hud.TopHud;

import java.util.EnumSet;

public final class TopHudVisibility {

    private final TopHud topHud;
    private final EnumSet<TopHudBlocker> blockers = EnumSet.noneOf(TopHudBlocker.class);

    public TopHudVisibility(TopHud topHud) {
        this.topHud = topHud;
    }

    public void setBlocked(TopHudBlocker blocker, boolean blocked) {
        if (blocked) {
            blockers.add(blocker);
        } else {
            blockers.remove(blocker);
        }

        topHud.setEnabled(blockers.isEmpty());
    }

    public boolean isBlocked() {
        return !blockers.isEmpty();
    }
}
