package xyz.angames.astolfoclient.client.render.compat;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.rendertype.RenderType;

@FunctionalInterface
public interface MultiBufferSource {
   VertexConsumer getBuffer(RenderType var1);
}
