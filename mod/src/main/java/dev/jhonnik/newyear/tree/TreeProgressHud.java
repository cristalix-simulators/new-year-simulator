package dev.jhonnik.newyear.tree;

import dev.jhonnik.newyear.player.hud.tophud.TopHudBlocker;
import dev.jhonnik.newyear.player.hud.tophud.TopHudVisibility;
import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.Bean;
import dev.xdark.clientapi.render.font.Font;
import gg.cristalix.enginex.color.palette.Palette;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;
import gg.cristalix.enginex.render.context.type.Overlay;

public class TreeProgressHud extends VerticalLayout implements Bean {

    private final TopHudVisibility topHudVisibility;
    private final Text nameText;
    private final Text durabilityText;
    private final Text actionText;

    public TreeProgressHud(TopHudVisibility topHudVisibility) {
        this.topHudVisibility = topHudVisibility;

        nameText = new Text().setFont(Font.MINECRAFT_FIVE).setScale(1.24).setOriginAndAlign(Relative.CENTER);
        durabilityText = new Text().setScale(1).setOriginAndAlign(Relative.CENTER);
        actionText = new Text("\uE3FE §7Для добычи")
                .setScale(1)
                .setPos(new V3(0, 4))
                .setOriginAndAlign(Relative.CENTER);

        setInset(12);
        setSpacing(6);
        setColor(Palette.BLACK_62);
        setCarveSize(2);
        setPos(new V3(0, 18));
        setOriginAndAlign(Relative.TOP);
        setSkipRenderWhenPlayerListOpen(true);
        setSkipRenderWhenDebugInfoOpen(true);
        setEnabled(false);

        addChild(nameText, durabilityText, actionText);
    }

    @Override
    public void init() {
        Overlay.add(this);

        MessageService.registerListener(
                TreeFocusPayload.class,
                TreeFocusPayload.CHANNEL,
                this::update
        );
    }

    private void update(TreeFocusPayload payload) {
        boolean visible = payload.isVisible();

        setEnabled(visible);
        topHudVisibility.setBlocked(TopHudBlocker.TREE_FOCUSED, visible);

        if (!visible) {
            return;
        }

        nameText.setValue("§f" + payload.getDisplayName());
        durabilityText.setValue(
                "§7Прочность: §f" + payload.getDurability() + " / " + payload.getMaxDurability()
        );
    }
}
