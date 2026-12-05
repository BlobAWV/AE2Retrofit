package blobawv.ae2retrofit.client.render;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

import net.minecraft.block.BlockState;
import net.minecraft.client.renderer.model.BakedQuad;
import net.minecraft.client.renderer.model.IBakedModel;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.util.Direction;
import net.minecraft.util.math.vector.Matrix4f;
import net.minecraft.util.math.vector.Quaternion;
import net.minecraft.util.math.vector.Vector3f;
import net.minecraft.util.math.vector.Vector4f;
import net.minecraftforge.client.model.data.IModelData;

import appeng.block.storage.DriveSlotsState;
import appeng.client.render.DelegateBakedModel;
import appeng.client.render.model.DriveModelData;
import blobawv.ae2retrofit.block.ExtendedDriveBlock;

public class ExDriveBakedModel extends DelegateBakedModel {

    private final Map<Item, IBakedModel> bakedCells;
    private final IBakedModel defaultCell;

    public ExDriveBakedModel(IBakedModel bakedBase, Map<Item, IBakedModel> cellModels, IBakedModel defaultCell) {
        super(bakedBase);
        this.bakedCells = cellModels;
        this.defaultCell = defaultCell;
    }

    public static void getSlotOrigin(int row, int col, int disk, Vector3f translation) {
        final float xOffset = (9 - col * 8) / 16.0f;
        final float yOffset = (13 - row * 3) / 16.0f;
        final float zOffset = disk == 0 ? (1 / 16.0f) : (13 / 16.0f);
        translation.set(xOffset, yOffset, zOffset);
    }

    public static void getSlotTransform(int row, int col, int disk, Matrix4f out) {
        out.setIdentity();
        final Vector3f t = new Vector3f();
        getSlotOrigin(row, col, disk, t);
        if (disk == 0) {
            out.translate(t);
        } else {
            out.mul(new Quaternion(Vector3f.YP, (float) Math.PI, false));
            out.translate(new Vector3f(1f - t.getX(), t.getY(), 15f / 16f));
        }
    }

    @Nonnull
    @Override
    public List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side, @Nonnull Random rand,
                                    @Nonnull IModelData extraData) {
        List<BakedQuad> result = new ArrayList<>(super.getQuads(state, side, rand, extraData));
        if (!extraData.hasProperty(DriveModelData.STATE)) return result;
        DriveSlotsState slotsState = extraData.getData(DriveModelData.STATE);
        if (slotsState == null) return result;

        final Matrix4f blockstateRotation = buildBlockstateRotation(state);
        final Matrix4f slotMatrix = new Matrix4f();
        final Matrix4f combined = new Matrix4f();

        final Direction[] cellFaces = { Direction.NORTH, Direction.UP, Direction.DOWN };

        for (int disk = 0; disk < 2; disk++) {
            for (int row = 0; row < 5; row++) {
                for (int col = 0; col < 2; col++) {
                    final int slot = disk * 10 + row * 2 + col;
                    final Item cell = slotsState.getCell(slot);
                    final IBakedModel cellModel = getCellChassisModel(cell);
                    if (cellModel == null) continue;

                    getSlotTransform(row, col, disk, slotMatrix);
                    combined.set(blockstateRotation);
                    combined.mul(slotMatrix);

                    for (Direction cellFace : cellFaces) {
                        for (BakedQuad quad : cellModel.getQuads(state, cellFace, rand, extraData)) {
                            Direction newFace = rotateDirection(cellFace, combined);

                            if (side == null || newFace == side) {
                                result.add(transformQuad(quad, combined, side != null ? side : newFace));
                            }
                        }
                    }
                }
            }
        }
        return result;
    }

    @Override
    public boolean isAmbientOcclusion() {
        return false;
    }

    public IBakedModel getCellChassisModel(Item cell) {
        if (cell == null) return bakedCells.get(Items.AIR);
        final IBakedModel model = bakedCells.get(cell);
        return model != null ? model : defaultCell;
    }

    private static Direction rotateDirection(Direction dir, Matrix4f matrix) {
        if (dir == null) return null;
        final Vector4f v = new Vector4f(dir.getXOffset(), dir.getYOffset(), dir.getZOffset(), 0f);
        v.transform(matrix);
        final float ax = Math.abs(v.getX()), ay = Math.abs(v.getY()), az = Math.abs(v.getZ());
        if (ax >= ay && ax >= az) return v.getX() > 0 ? Direction.EAST : Direction.WEST;
        if (ay >= az) return v.getY() > 0 ? Direction.UP : Direction.DOWN;
        return v.getZ() > 0 ? Direction.SOUTH : Direction.NORTH;
    }

    private static BakedQuad transformQuad(BakedQuad quad, Matrix4f matrix, Direction newFace) {
        final int[] src = quad.getVertexData();
        final int[] dst = src.clone();

        for (int i = 0; i < 4; i++) {
            final int base = i * 8;
            final float x = Float.intBitsToFloat(dst[base]);
            final float y = Float.intBitsToFloat(dst[base + 1]);
            final float z = Float.intBitsToFloat(dst[base + 2]);
            final Vector4f pos = new Vector4f(x, y, z, 1f);
            pos.transform(matrix);
            dst[base]     = Float.floatToIntBits(pos.getX());
            dst[base + 1] = Float.floatToIntBits(pos.getY());
            dst[base + 2] = Float.floatToIntBits(pos.getZ());

            final int packedNormal = dst[base + 7];
            final float nx = ((byte) (packedNormal & 0xFF)) / 127f;
            final float ny = ((byte) ((packedNormal >> 8) & 0xFF)) / 127f;
            final float nz = ((byte) ((packedNormal >> 16) & 0xFF)) / 127f;
            final Vector4f normalVec = new Vector4f(nx, ny, nz, 0f);
            normalVec.transform(matrix);
            dst[base + 7] = (Math.round(normalVec.getX() * 127f) & 0xFF)
                    | ((Math.round(normalVec.getY() * 127f) & 0xFF) << 8)
                    | ((Math.round(normalVec.getZ() * 127f) & 0xFF) << 16);
        }

        if (newFace != null) {
            float x0 = Float.intBitsToFloat(dst[0]);
            float y0 = Float.intBitsToFloat(dst[1]);
            float z0 = Float.intBitsToFloat(dst[2]);
            float x1 = Float.intBitsToFloat(dst[8]);
            float y1 = Float.intBitsToFloat(dst[9]);
            float z1 = Float.intBitsToFloat(dst[10]);
            float x2 = Float.intBitsToFloat(dst[16]);
            float y2 = Float.intBitsToFloat(dst[17]);
            float z2 = Float.intBitsToFloat(dst[18]);
            float x3 = Float.intBitsToFloat(dst[24]);
            float y3 = Float.intBitsToFloat(dst[25]);
            float z3 = Float.intBitsToFloat(dst[26]);

            float dx0 = x2 - x0;
            float dy0 = y2 - y0;
            float dz0 = z2 - z0;
            float dx1 = x3 - x1;
            float dy1 = y3 - y1;
            float dz1 = z3 - z1;

            float nx = dy0 * dz1 - dz0 * dy1;
            float ny = dz0 * dx1 - dx0 * dz1;
            float nz = dx0 * dy1 - dy0 * dx1;

            float dot = nx * newFace.getXOffset() + ny * newFace.getYOffset() + nz * newFace.getZOffset();
            if (dot < 0) {
                for (int i = 0; i < 8; i++) {
                    int temp = dst[8 + i];
                    dst[8 + i] = dst[24 + i];
                    dst[24 + i] = temp;
                }
            }
        }

        return new BakedQuad(dst, quad.getTintIndex(), newFace, quad.getSprite(), false);
    }

    private static Matrix4f buildBlockstateRotation(@Nullable BlockState state) {
        final Matrix4f m = new Matrix4f();
        m.setIdentity();
        if (state == null || !state.hasProperty(ExtendedDriveBlock.FACING)) return m;
        final Direction facing = state.get(ExtendedDriveBlock.FACING);
        final int spin = state.hasProperty(ExtendedDriveBlock.SPIN) ? state.get(ExtendedDriveBlock.SPIN) : 0;

        if (facing == null || facing == Direction.NORTH) return m;

        final Matrix4f tPos = new Matrix4f();
        tPos.setIdentity();
        tPos.translate(new Vector3f(0.5f, 0.5f, 0.5f));

        final Matrix4f tNeg = new Matrix4f();
        tNeg.setIdentity();
        tNeg.translate(new Vector3f(-0.5f, -0.5f, -0.5f));

        final Matrix4f rot = new Matrix4f();
        rot.setIdentity();

        float xDeg = 0, yDeg = 0;
        switch (facing) {
            case SOUTH: yDeg = 180; break;
            case EAST:  yDeg = 270; break;
            case WEST:  yDeg = 90;  break;
            case UP:
                xDeg = 90;
                yDeg = spin * 90;
                break;
            case DOWN:
                xDeg = 270;
                yDeg = spin * 90;
                break;
            default: return m;
        }

        if (yDeg != 0) rot.mul(new Quaternion(Vector3f.YP, (float) Math.toRadians(yDeg), false));
        if (xDeg != 0) rot.mul(new Quaternion(Vector3f.XP, (float) Math.toRadians(xDeg), false));

        m.mul(tPos);
        m.mul(rot);
        m.mul(tNeg);
        return m;
    }
}