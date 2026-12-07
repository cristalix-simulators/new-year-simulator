package dev.jhonnik.newyear.patron;

import dev.matswuuu.simulator.visual.display.model.ModelDisplay;
import dev.xdark.clientapi.opengl.GlStateManager;
import dev.xdark.clientapi.render.bedrock.BedrockRenderContext;
import gg.cristalix.enginex.element.model.type.UIBedrockModel;

/**
 * A patron model of the menu, drawn black while it is not known yet.
 */
final class PatronModel extends UIBedrockModel {

    private final ModelDisplay display;
    private boolean silhouette;

    PatronModel(ModelDisplay display) {
        super(display.getPath());
        this.display = display;

        setAnimation(display.getAnimation());
        setLight(false);
        setInteractive(false);
    }

    void setSilhouette(boolean silhouette) {
        this.silhouette = silhouette;
    }

    @Override
    public String getForceTexture() {
        return display.getTexturePath();
    }

    @Override
    public void pre(BedrockRenderContext context) {
        super.pre(context);

        if (silhouette) {
            GlStateManager.color(0, 0, 0, 1);
        } else {
            GlStateManager.color(1, 1, 1, 1);
        }
    }

    @Override
    public void post(BedrockRenderContext context) {
        super.post(context);
        GlStateManager.resetColor();
    }
}
