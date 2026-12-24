package com.scp173.client;

import com.scp173.Scp173Entity;
import com.scp173.Scp173Mod;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;

public class Scp173Renderer extends EntityRenderer<Scp173Entity, Scp173RenderState> {
    private static final Identifier TEXTURE = Scp173Mod.id("textures/entity/scp173.png");

    public Scp173Renderer(EntityRendererFactory.Context context) {
        super(context);
        shadowRadius = 0.4f;
    }

    @Override
    public Scp173RenderState createRenderState() {
        return new Scp173RenderState();
    }

    @Override
    public void updateRenderState(Scp173Entity entity, Scp173RenderState state, float tickDelta) {
        super.updateRenderState(entity, state, tickDelta);
        state.yaw = MathHelper.lerpAngleDegrees(tickDelta, entity.prevBodyYaw, entity.bodyYaw);
    }

    @Override
    public void render(Scp173RenderState state, MatrixStack matrices, VertexConsumerProvider consumers, int light) {
        matrices.push();
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(180 - state.yaw));
        MatrixStack.Entry entry = matrices.peek();
        VertexConsumer buffer = consumers.getBuffer(RenderLayer.getEntityCutoutNoCull(TEXTURE));
        for (float[] q : Scp173Model.QUADS) {
            // q: нормаль (3 числа), затем 4 вершины по x, y, z, u, v
            for (int i = 3; i < q.length; i += 5) {
                buffer.vertex(entry, q[i], q[i + 1], q[i + 2])
                        .color(255, 255, 255, 255)
                        .texture(q[i + 3], q[i + 4])
                        .overlay(OverlayTexture.DEFAULT_UV)
                        .light(light)
                        .normal(entry, q[0], q[1], q[2]);
            }
        }
        matrices.pop();
        super.render(state, matrices, consumers, light);
    }
}
