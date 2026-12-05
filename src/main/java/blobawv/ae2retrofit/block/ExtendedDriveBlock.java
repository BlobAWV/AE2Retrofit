package blobawv.ae2retrofit.block;

import javax.annotation.Nullable;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.material.Material;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.state.DirectionProperty;
import net.minecraft.state.IntegerProperty;
import net.minecraft.state.StateContainer;
import net.minecraft.util.ActionResultType;
import net.minecraft.util.Direction;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.BlockRayTraceResult;
import net.minecraft.world.World;

import appeng.block.AEBaseBlock;
import appeng.block.AEBaseTileBlock;
import appeng.container.ContainerLocator;
import appeng.container.ContainerOpener;
import appeng.util.InteractionUtil;

import blobawv.ae2retrofit.container.ExtendedDriveContainer;
import blobawv.ae2retrofit.tile.ExtendedDriveTileEntity;

public class ExtendedDriveBlock extends AEBaseTileBlock<ExtendedDriveTileEntity> {

    public static final DirectionProperty FACING = DirectionProperty.create("facing",
            Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST,
            Direction.UP, Direction.DOWN);
    public static final IntegerProperty SPIN = IntegerProperty.create("spin", 0, 3);

    public ExtendedDriveBlock() {
        super(AEBaseBlock.defaultProps(Material.IRON).notSolid());
        this.setDefaultState(this.getDefaultState().with(FACING, Direction.NORTH).with(SPIN, 0));
    }

    @Override
    protected void fillStateContainer(StateContainer.Builder<Block, BlockState> builder) {
        super.fillStateContainer(builder);
        builder.add(FACING, SPIN);
    }

    @Override
    protected BlockState updateBlockStateFromTileEntity(BlockState currentState, ExtendedDriveTileEntity te) {
        Direction forward = te.getForward();
        Direction up = te.getUp();
        int spin = 0;
        if (forward == Direction.UP) {
            if (up == Direction.EAST) spin = 1;
            else if (up == Direction.NORTH) spin = 2;
            else if (up == Direction.WEST) spin = 3;
        } else if (forward == Direction.DOWN) {
            if (up == Direction.EAST) spin = 1;
            else if (up == Direction.SOUTH) spin = 2;
            else if (up == Direction.WEST) spin = 3;
        }
        return currentState.with(FACING, forward).with(SPIN, spin);
    }

    @Override
    public ActionResultType onActivated(World w, BlockPos pos, PlayerEntity p, Hand hand,
                                        @Nullable ItemStack heldItem, BlockRayTraceResult hit) {
        if (InteractionUtil.isInAlternateUseMode(p)) return ActionResultType.PASS;
        final ExtendedDriveTileEntity tg = this.getTileEntity(w, pos);
        if (tg != null) {
            if (!w.isRemote()) {
                ContainerOpener.openContainer(ExtendedDriveContainer.TYPE, p, ContainerLocator.forTileEntity(tg));
            }
            return ActionResultType.func_233537_a_(w.isRemote());
        }
        return ActionResultType.PASS;
    }
}