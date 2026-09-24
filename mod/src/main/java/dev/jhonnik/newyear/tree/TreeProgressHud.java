package dev.jhonnik.newyear.tree;

import dev.jhonnik.newyear.player.hud.tophud.TopHudBlocker;
import dev.jhonnik.newyear.player.hud.tophud.TopHudVisibility;
import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.Bean;
import dev.xdark.clientapi.event.lifecycle.GameTickPre;
import dev.xdark.clientapi.render.font.Font;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.color.palette.Palette;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.carved.ProgressBar;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;
import gg.cristalix.enginex.event.tick.PreTickEvent;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;
import gg.cristalix.enginex.render.context.type.Overlay;

public class TreeProgressHud extends VerticalLayout implements Bean {

    private final TopHudVisibility topHudVisibility;
    private final Text nameText;
    private final Text durabilityText;
    private final Text actionText;
    private final ProgressBar cooldownBar;

    private boolean visible;
    private long cooldownEndsAt;
    private long cooldownTotalMillis;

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

        cooldownBar = new ProgressBar()
                .setSize(new V3(70, 5))
                .setPos(new V3(0, 18))
                .setOriginAndAlign(Relative.CENTER)
                .setCarveSize(1)
                .setOutline(2)
                .setColor(Palette.BLACK_62);

        cooldownBar.getBar().setColor(Palette.GRAY_LIGHT).setPosZ(-0.02);
    }

    @Override
    public void init() {
        Overlay.add(this);

        MessageService.registerListener(
                TreeFocusPayload.class,
                TreeFocusPayload.CHANNEL,
                this::update
        );

        Enginex.registerEvent(GameTickPre.class, event -> updateCooldownBar());

        Overlay.add(cooldownBar);
    }

    private void update(TreeFocusPayload payload) {
        visible = payload.isVisible();

        setEnabled(visible);
        topHudVisibility.setBlocked(TopHudBlocker.TREE_FOCUSED, visible);

        if (!visible) {
            cooldownBar.setEnabled(false);
            return;
        }

        nameText.setValue("§f" + payload.getDisplayName());
        durabilityText.setValue(
                "§7Прочность: §f"
                        + payload.getDurability()
                        + " / "
                        + payload.getMaxDurability()
        );

        cooldownTotalMillis = payload.getTotalCooldownMillis();
        cooldownEndsAt = System.currentTimeMillis() + payload.getRemainingCooldownMillis();

        updateCooldownBar();
    }

    private void updateCooldownBar() {
        if (!visible || cooldownTotalMillis <= 0 || Enginex.getGameSettings().getThirdPersonView() != 0) {
            cooldownBar.setEnabled(false);
            return;
        }

        long remaining = Math.max(0L, cooldownEndsAt - System.currentTimeMillis());

        double progress = 1.0 - Math.min(1.0, (double) remaining / cooldownTotalMillis);

        cooldownBar.setProgressInstant(progress);
        cooldownBar.setEnabled(true);
    }
}
