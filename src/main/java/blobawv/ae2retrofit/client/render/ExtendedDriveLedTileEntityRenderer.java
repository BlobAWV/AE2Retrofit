package blobawv.ae2retrofit.client.render;

import appeng.client.render.FacingToRotation;
import com.mojang.blaze3d.matrix.MatrixStack;
import com.mojang.blaze3d.vertex.IVertexBuilder;

import net.minecraft.client.renderer.IRenderTypeBuffer;
import net.minecraft.client.renderer.tileentity.TileEntityRenderer;
import net.minecraft.client.renderer.tileentity.TileEntityRendererDispatcher;
import net.minecraft.util.math.vector.Matrix4f;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import blobawv.ae2retrofit.tile.ExtendedDriveTileEntity;

@OnlyIn(Dist.CLIENT)
public class ExtendedDriveLedTileEntityRenderer extends TileEntityRenderer<ExtendedDriveTileEntity> {

    public ExtendedDriveLedTileEntityRenderer(TileEntityRendererDispatcher dispatcher) {
        super(dispatcher);
    }

    @Override
    public void render(ExtendedDriveTileEntity drive, float partialTicks, MatrixStack ms,
                       IRenderTypeBuffer buffers, int combinedLightIn, int combinedOverlayIn) {
        if (drive.getCellCount() != 20) {
            throw new IllegalStateException("Expected extended drive to have 20 slots");
        }

        ms.push();
        ms.translate(0.5, 0.5, 0.5);
        FacingToRotation.get(drive.getForward(), drive.getUp()).push(ms);
        ms.translate(-0.5, -0.5, -0.5);

        final IVertexBuilder buffer = buffers.getBuffer(ExtendedCellLedRenderer.RENDER_LAYER);
        final Matrix4f cellTransform = new Matrix4f();

        for (int disk = 0; disk < 2; disk++) {
            for (int row = 0; row < 5; row++) {
                for (int col = 0; col < 2; col++) {
                    ExDriveBakedModel.getSlotTransform(row, col, disk, cellTransform);
                    final Matrix4f combined = ms.getLast().getMatrix().copy();
                    combined.mul(cellTransform);
                    final int slot = disk * 10 + row * 2 + col;
                    ExtendedCellLedRenderer.renderLed(drive, slot, buffer, combined);
                }
            }
        }

        ms.pop();
    }
}