package dev.jhonnik.newyear.player.hud.tophud;

import dev.matswuuu.simulator.player.hud.TopHud;

public final class TopHudVisibility {

    private final TopHud topHud;
    private boolean flowerHovered;
    private boolean treeFocused;

    public TopHudVisibility(TopHud topHud) {
        this.topHud = topHud;
    }

    public void setFlowerHovered(boolean value) {
        flowerHovered = value;
        refresh();
    }

    public void setTreeFocused(boolean value) {
        treeFocused = value;
        refresh();
    }

    private void refresh() {
        topHud.setEnabled(!flowerHovered && !treeFocused);
    }
}
