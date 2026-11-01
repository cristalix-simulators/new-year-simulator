package dev.jhonnik.newyear.tree;

import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.Bean;
import dev.xdark.clientapi.entity.EntityPlayerSP;
import dev.xdark.clientapi.event.lifecycle.GameTickPre;
import dev.xdark.clientapi.opengl.GlStateManager;
import dev.xdark.clientapi.render.BufferBuilder;
import dev.xdark.clientapi.render.DefaultVertexFormats;
import dev.xdark.clientapi.render.Tessellator;
import dev.xdark.clientapi.world.World;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.color.Color;
import gg.cristalix.enginex.color.palette.Palette;
import gg.cristalix.enginex.element.Container;
import gg.cristalix.enginex.element.Rectangle;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.math.V3;
import gg.cristalix.enginex.render.context.type.Overlay;
import gg.cristalix.enginex.render.context.type.WorldContext;
import org.lwjgl.opengl.GL11;

public final class TreeWeakSpotVisual extends Container implements Bean {

    private final Container marker = new Container();
    private TreeWeakSpotPayload view;
    private World world;

    public TreeWeakSpotVisual() {
        setOrigin(new V3());
        setSize(new V3());
        setInteractive(false);
        setWorldRenderDistance(8);
        setEnableFrustumCulling(false);
        setEnabled(false);

        marker.setOrigin(new V3());
        marker.setSize(new V3());
        marker.setInteractive(false);
        marker.setEnableFrustumCulling(false);

        addOctagon(1.0, 0, Palette.YELLOW_LIGHT);
        addOctagon(0.72, -0.03, Palette.YELLOW);

        addChild(marker);
    }

    private void addOctagon(double radius, double depth, Color color) {
        double cut = Math.sqrt(2.0) - 1.0;

        double[][] vertices = {
            {
                -cut, -1
            },
            {
                -1, -cut
            },
            {
                -1, cut
            },
            {
                -cut, 1
            },
            {
                cut, 1
            },
            {
                1, cut
            },
            {
                1, -cut
            },
            {
                cut, -1
            }
        };

        Rectangle polygon = new Rectangle() {
            @Override
            public void render(double partialTicks, double mouseX, double mouseY) {
                applyColor();

                Tessellator tessellator = Enginex.getClientApi().tessellator();

                BufferBuilder builder = tessellator.getBufferBuilder();

                GlStateManager.disableTexture2D();

                try {
                    builder.begin(GL11.GL_TRIANGLE_FAN, DefaultVertexFormats.POSITION);

                    builder.pos(0, 0, 0).endVertex();

                    for (int i = 0; i <= vertices.length; i++) {
                        double[] vertex = vertices[i % vertices.length];

                        builder.pos(
                                vertex[0] * radius,
                                vertex[1] * radius,
                                0
                        ).endVertex();
                    }

                    tessellator.draw();
                } finally {
                    GlStateManager.enableTexture2D();
                    GlStateManager.disableBlend();
                }
            }
        };

        polygon.setPos(new V3(0, 0, depth));
        polygon.setColor(color);
        polygon.setInteractive(false);
        polygon.setEnableFrustumCulling(false);

        marker.addChild(polygon);
    }

    @Override
    public void init() {
        WorldContext.add(this);

        MessageService.registerListener(
                TreeWeakSpotPayload.class,
                TreeWeakSpotPayload.CHANNEL,
                payload -> Enginex.getMinecraft().execute(
                        () -> apply(payload)
                )
        );

        Enginex.registerEvent(GameTickPre.class, event -> refresh());
    }

    private void apply(TreeWeakSpotPayload payload) {
        EntityPlayerSP player = Enginex.getMinecraft().getPlayer();

        view = payload.isVisible() ? payload : null;
        world = player == null ? null : player.getWorld();

        if (view != null) {
            setPos(new V3(
                    view.getX() + view.getNormalX() * 0.012,
                    view.getY(),
                    view.getZ() + view.getNormalZ() * 0.012
            ));

            double yaw = Math.toDegrees(
                    Math.atan2(view.getNormalX(), -view.getNormalZ())
            );

            marker.setRotation(new V3(0, yaw, 0));
            marker.setScale(view.getHalfSize() * 16);
        }

        refresh();
    }

    private void refresh() {
        EntityPlayerSP player = Enginex.getMinecraft().getPlayer();

        if (player == null || player.getWorld() != world) {
            view = null;
        }

        setEnabled(view != null && Enginex.getScreen() == null);
    }

    @Override
    public void destroy() {
        WorldContext.remove(this);
        view = null;
        world = null;
        setEnabled(false);
    }
}
