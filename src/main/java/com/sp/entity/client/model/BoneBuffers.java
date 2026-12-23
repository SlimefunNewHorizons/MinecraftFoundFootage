package com.sp.entity.client.model;

import com.mojang.blaze3d.systems.RenderSystem;
import com.sp.compat.RendererCompat;
import foundry.veil.api.client.render.VeilRenderSystem;
import net.minecraft.client.gl.VertexBuffer;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.client.render.VertexFormats;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;

import java.util.IdentityHashMap;
import java.util.Map;

/**
 * The meshes of a model's bones on the graphics card, sent there once: moving a bone is then one matrix, instead of
 * working out thousands of vertices every frame.
 */
public final class BoneBuffers {
    // Places in the entity vertex format of what is the same for a whole mob, given per draw instead of per vertex
    private static final int COLOR = 1, OVERLAY = 3, LIGHT = 4;
    private final Map<float[], VertexBuffer> buffers = new IdentityHashMap<>();

    /**
     * Whether meshes can be drawn like this now. Not under a shader pack or the game's own lighting: those read what
     * only comes with loose vertices.
     */
    public static boolean usable() {
        return !RendererCompat.shaderPackInUse() && VeilRenderSystem.renderer().getDeferredRenderer().isActive();
    }

    /**
     * Frees the graphics card's memory; the meshes are sent again if they are drawn again.
     */
    public void close() {
        this.buffers.values().forEach(VertexBuffer::close);
        this.buffers.clear();
    }

    /**
     * What the next {@link #draw}s look like: overlay and light packed as the game does.
     */
    public void look(int light, int overlay, float red, float green, float blue, float alpha) {
        GL20.glVertexAttrib4f(COLOR, red, green, blue, alpha);
        GL30.glVertexAttribI2i(OVERLAY, overlay & 0xFFFF, overlay >> 16 & 0xFFFF);
        GL30.glVertexAttribI2i(LIGHT, light & 0xFFFF, light >> 16 & 0xFFFF);
    }

    /**
     * Draws a mesh (see {@link PartygoerMesh.Bone#quads}) with the shader and the textures in use.
     */
    public void draw(float[] quads, Matrix4f position) {
        if (quads.length == 0) return;
        VertexBuffer buffer = this.buffers.computeIfAbsent(quads, BoneBuffers::upload);
        buffer.bind();
        buffer.draw(new Matrix4f(RenderSystem.getModelViewMatrix()).mul(position), RenderSystem.getProjectionMatrix(), RenderSystem.getShader());
    }

    private static VertexBuffer upload(float[] d) {
        BufferBuilder builder = new BufferBuilder(d.length / 8 * VertexFormats.POSITION_COLOR_TEXTURE_OVERLAY_LIGHT_NORMAL.getVertexSizeByte());
        builder.begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_COLOR_TEXTURE_OVERLAY_LIGHT_NORMAL);
        for (int i = 0; i < d.length; i += 8) {
            builder.vertex(d[i] / 16.0F, d[i + 1] / 16.0F, d[i + 2] / 16.0F, 1, 1, 1, 1, d[i + 3], d[i + 4], 0, 0, d[i + 5], d[i + 6], d[i + 7]);
        }
        VertexBuffer buffer = new VertexBuffer(VertexBuffer.Usage.STATIC);
        buffer.bind();
        buffer.upload(builder.end());
        for (int attribute : new int[]{COLOR, OVERLAY, LIGHT}) GL20.glDisableVertexAttribArray(attribute);
        return buffer;
    }
}
