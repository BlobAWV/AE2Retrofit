package blobawv.ae2retrofit.block;

import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.state.BooleanProperty;
import net.minecraft.state.StateContainer;
import net.minecraft.util.ActionResultType;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.BlockRayTraceResult;
import net.minecraft.world.World;

import appeng.block.AEBaseTileBlock;
import appeng.container.ContainerLocator;
import appeng.container.ContainerOpener;
import appeng.util.InteractionUtil;

import blobawv.ae2retrofit.container.ExtendedMolecularAssemblerContainer;
import blobawv.ae2retrofit.tile.ExtendedMolecularAssemblerTileEntity;

public class ExtendedMolecularAssemblerBlock extends AEBaseTileBlock<ExtendedMolecularAssemblerTileEntity> {

    public static final BooleanProperty POWERED = BooleanProperty.create("powered");

    public ExtendedMolecularAssemblerBlock(AbstractBlock.Properties props) {
        super(props.notSolid().setOpaque((state, world, pos) -> false).setSuffocates((state, world, pos) -> false).setBlocksVision((state, world, pos) -> false));
        setDefaultState(getDefaultState().with(POWERED, false));
    }

    @Override
    protected void fillStateContainer(StateContainer.Builder<Block, BlockState> builder) {
        super.fillStateContainer(builder);
        builder.add(POWERED);
    }

    @Override
    protected BlockState updateBlockStateFromTileEntity(BlockState currentState, ExtendedMolecularAssemblerTileEntity te) {
        return currentState.with(POWERED, te.isPowered());
    }

    @Override
    public ActionResultType onBlockActivated(BlockState state, World w, BlockPos pos, PlayerEntity p, Hand hand, BlockRayTraceResult hit) {
        final ExtendedMolecularAssemblerTileEntity tg = this.getTileEntity(w, pos);
        if (tg != null && !InteractionUtil.isInAlternateUseMode(p)) {
            if (!w.isRemote()) {
                ContainerOpener.openContainer(ExtendedMolecularAssemblerContainer.TYPE, p, ContainerLocator.forTileEntitySide(tg, hit.getFace()));
            }
            return ActionResultType.func_233537_a_(w.isRemote());
        }
        return super.onBlockActivated(state, w, pos, p, hand, hit);
    }
}