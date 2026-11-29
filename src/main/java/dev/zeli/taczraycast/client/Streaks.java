package dev.zeli.taczraycast.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexSorting;
import dev.zeli.taczraycast.TaczRaycast;
import java.util.function.Consumer;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4fStack;
import org.joml.Vector3f;

/**
 * Glowing streaks drawn as two crossed planes from tail to head, so they never read as paper-thin from the side.
 * Geometry is camera-relative and full-bright, and only adds light: a streak never darkens what is behind it.
 * Client thread only.
 */
final class Streaks {
    // Reused: streaks are drawn every frame, so fresh vectors would pile up garbage.
    private static final Vector3f DIRECTION = new Vector3f(), SIDE_A = new Vector3f(), SIDE_B = new Vector3f();
    private static SpriteSet sprites;

    private Streaks() {
    }

    /** Captures the sprite set; the type never spawns particles, so its provider makes none. */
    static void register(RegisterParticleProvidersEvent event) {
        event.registerSpriteSet(TaczRaycast.STREAK.get(), set -> {
            sprites = set;
            return (type, level, x, y, z, dx, dy, dz) -> null;
        });
    }

    /** The streak sprite, or null before particle textures have loaded. */
    static TextureAtlasSprite sprite() {
        SpriteSet set = sprites;
        return set == null ? null : set.get(0, 1);
    }

    /** Draws everything {@code geometry} adds in one batch, in the level's camera space. */
    static void draw(RenderLevelStageEvent event, Consumer<VertexConsumer> geometry) {
        Matrix4fStack view = RenderSystem.getModelViewStack();
        view.pushMatrix();
        view.set(event.getModelViewMatrix());
        RenderSystem.applyModelViewMatrix();
        RenderSystem.backupProjectionMatrix();
        RenderSystem.setProjectionMatrix(event.getProjectionMatrix(), VertexSorting.DISTANCE_TO_ORIGIN);
        try {
            BufferBuilder buffer = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
            geometry.accept(buffer);
            MeshData mesh = buffer.build();
            if (mesh != null) {
                Type.STREAKS.draw(mesh);
            }
        } finally {
            RenderSystem.restoreProjectionMatrix();
            view.popMatrix();
            RenderSystem.applyModelViewMatrix();
        }
    }

    /**
     * One streak from tail to head. {@code widthA} and {@code widthB} are the full widths of the two planes;
     * {@code rgb} is 0xRRGGBB.
     */
    static void crossed(VertexConsumer out, TextureAtlasSprite sprite, float headX, float headY, float headZ, float tailX, float tailY, float tailZ,
                        float widthA, float widthB, int rgb, float alpha) {
        Vector3f direction = DIRECTION.set(headX - tailX, headY - tailY, headZ - tailZ);
        if (direction.lengthSquared() < 1.0E-8F) {
            direction.set(0, 1, 0);
        } else {
            direction.normalize();
        }
        Vector3f sideA = SIDE_A.set(direction).cross(0, 0, 1);
        if (sideA.lengthSquared() < 0.001F) {
            sideA.set(direction).cross(0, 1, 0);
        }
        sideA.normalize().mul(widthA * 0.5F);
        Vector3f sideB = SIDE_B.set(direction).cross(sideA).normalize().mul(widthB * 0.5F);
        float r = (rgb >> 16 & 255) / 255F, g = (rgb >> 8 & 255) / 255F, b = (rgb & 255) / 255F;
        face(out, sprite, headX, headY, headZ, tailX, tailY, tailZ, sideA, r, g, b, alpha);
        face(out, sprite, headX, headY, headZ, tailX, tailY, tailZ, sideB, r, g, b, alpha);
    }

    private static void face(VertexConsumer out, TextureAtlasSprite sprite, float hx, float hy, float hz, float tx, float ty, float tz,
                             Vector3f side, float r, float g, float b, float a) {
        float u0 = sprite.getU0(), u1 = sprite.getU1(), v0 = sprite.getV0(), v1 = sprite.getV1();
        out.addVertex(hx - side.x, hy - side.y, hz - side.z).setUv(u0, v1).setColor(r, g, b, a);
        out.addVertex(tx - side.x, ty - side.y, tz - side.z).setUv(u0, v0).setColor(r, g, b, a);
        out.addVertex(tx + side.x, ty + side.y, tz + side.z).setUv(u1, v0).setColor(r, g, b, a);
        out.addVertex(hx + side.x, hy + side.y, hz + side.z).setUv(u1, v1).setColor(r, g, b, a);
    }

    /** Holds the render type; extending RenderType is how its state pieces are reached. */
    private abstract static class Type extends RenderType {
        /** Particle sprites, added light as lightning uses, depth-tested without writing depth, both sides drawn. */
        static final RenderType STREAKS = create(TaczRaycast.MOD_ID + ":streaks", DefaultVertexFormat.POSITION_TEX_COLOR, VertexFormat.Mode.QUADS, 1536, false, false,
                CompositeState.builder()
                        .setShaderState(new ShaderStateShard(GameRenderer::getPositionTexColorShader))
                        .setTextureState(new TextureStateShard(ResourceLocation.withDefaultNamespace("textures/atlas/particles.png"), false, false))
                        .setTransparencyState(LIGHTNING_TRANSPARENCY)
                        .setWriteMaskState(COLOR_WRITE)
                        .setCullState(NO_CULL)
                        .createCompositeState(false));

        private Type(String name, VertexFormat format, VertexFormat.Mode mode, int size, boolean crumbling, boolean sort, Runnable setup, Runnable clear) {
            super(name, format, mode, size, crumbling, sort, setup, clear);
        }
    }
}
