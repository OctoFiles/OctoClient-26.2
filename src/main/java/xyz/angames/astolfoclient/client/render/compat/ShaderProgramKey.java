package xyz.angames.astolfoclient.client.render.compat;

import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.ShaderDefines;
import net.minecraft.resources.Identifier;

public record ShaderProgramKey(Identifier configId, VertexFormat vertexFormat, ShaderDefines defines) {
}
