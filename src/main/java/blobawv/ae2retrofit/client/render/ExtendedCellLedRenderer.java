package blobawv.ae2retrofit.client.render;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.IVertexBuilder;

import net.minecraft.client.renderer.RenderState;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.util.math.vector.Matrix4f;
import net.minecraft.util.math.vector.Vector3f;

import org.lwjgl.opengl.GL11;

import appeng.api.implementations.tiles.IChestOrDrive;
import appeng.api.storage.cells.CellState;

public final class ExtendedCellLedRenderer {

    private static final Vector3f UNPOWERED_COLOR = new Vector3f(0, 0, 0);
    private static final Vector3f BLINK_COLOR = new Vector3f(1, 0.5f, 0.5f);

    private static final float L = 5f / 16f;
    private static final float R = 4f / 16f;
    private static final float T = 1f / 16f;
    private static final float B = -0.001f / 16f;
    private static final float FR = -0.001f / 16f;
    private static final float BA = 0.499f / 16f;

    private static final float[] LED_QUADS = {
            R, T, FR, L, T, FR, L, B, FR, R, B, FR,
            L, T, FR, L, T, BA, L, B, BA, L, B, FR,
            R, T, BA, R, T, FR, R, B, FR, R, B, BA,
            R, T, BA, L, T, BA, L, T, FR, R, T, FR,
            R, B, FR, L, B, FR, L, B, BA, R, B, BA,
    };

    public static final RenderType RENDER_LAYER = RenderType.makeType(
            "ae2retrofit_extended_drive_leds",
            DefaultVertexFormats.POSITION_COLOR_LIGHTMAP,
            GL11.GL_QUADS, 256, false, true,
            RenderType.State.getBuilder()
                    .transparency(new RenderState.TransparencyState("led_transparency",
                            () -> {
                                RenderSystem.enableBlend();
                                RenderSystem.blendFuncSeparate(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA, GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
                            },
                            () -> {
                                RenderSystem.disableBlend();
                                RenderSystem.defaultBlendFunc();
                            }))
                    .lightmap(new RenderState.LightmapState(true))
                    .build(false)
    );

    private ExtendedCellLedRenderer() {}

    public static void renderLed(IChestOrDrive drive, int slot, IVertexBuilder buffer, Matrix4f matrix) {
        final Vector3f color = getColorForSlot(drive, slot);
        if (color == null) return;
        for (int i = 0; i < LED_QUADS.length; i += 3) {
            final float x = LED_QUADS[i];
            final float y = LED_QUADS[i + 1];
            final float z = LED_QUADS[i + 2];
            buffer.pos(matrix, x, y, z)
                    .color(color.getX(), color.getY(), color.getZ(), 1f)
                    .lightmap(0xF000F0)
                    .endVertex();
        }
    }

    private static Vector3f getColorForSlot(IChestOrDrive drive, int slot) {
        final CellState state = drive.getCellStatus(slot);
        if (state == CellState.ABSENT) return null;
        if (!drive.isPowered()) return UNPOWERED_COLOR;

        Vector3f col;
        switch (state) {
            case EMPTY:
            case NOT_EMPTY:
                col = new Vector3f(0f, 1f, 0f); // Green
                break;
            case TYPES_FULL:
                col = new Vector3f(1f, 1f, 0f); // Yellow
                break;
            case FULL:
                col = new Vector3f(1f, 0f, 0f); // Red
                break;
            default:
                return UNPOWERED_COLOR;
        }

        if (drive.isCellBlinking(slot)) {
            final long t = System.currentTimeMillis() % 200;
            float f = (t - 100) / 200.0f + 0.5f;
            f = f < 0.5f ? 4 * f * f * f : 1 - (float) Math.pow(-2 * f + 2, 3) / 2;
            col = col.copy();
            col.lerp(BLINK_COLOR, f);
        }
        return col;
    }
}