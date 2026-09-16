package dev.jhonnik.newyear.tree;

import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.Bean;
import dev.xdark.clientapi.event.lifecycle.GameTickPre;
import dev.xdark.clientapi.util.EnumHand;
import gg.cristalix.enginex.Enginex;
import org.lwjgl.input.Mouse;

public class TreeAttackInput implements Bean {

    private boolean lastAttacking;

    @Override
    public void init() {
        Enginex.registerEvent(
                GameTickPre.class,
                event -> updateInput()
        );

        MessageService.registerListener(
                String.class,
                TreeAttackPayload.HIT_FEEDBACK_CHANNEL,
                ignored -> Enginex.getMinecraft().execute(() -> {
                    if (Enginex.getMinecraft().getPlayer() != null) {
                        Enginex.getMinecraft()
                                .getPlayer()
                                .swingArm(EnumHand.MAIN_HAND);
                    }
                })
        );
    }

    private void updateInput() {
        boolean attacking = Enginex.getScreen() == null && Mouse.isButtonDown(0);

        if (attacking == lastAttacking) return;
        lastAttacking = attacking;

        MessageService.get().sendJson(TreeAttackPayload.CHANNEL, new TreeAttackPayload(attacking));
    }
}
