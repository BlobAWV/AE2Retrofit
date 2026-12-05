package blobawv.ae2retrofit.block;

import net.minecraft.block.AbstractBlock;

import appeng.block.crafting.AbstractCraftingUnitBlock;

import blobawv.ae2retrofit.tile.MegaCoProcessorTileEntity;

public class MegaCoProcessorBlock extends AbstractCraftingUnitBlock<MegaCoProcessorTileEntity> {
    public MegaCoProcessorBlock(AbstractBlock.Properties props) {
        super(props, CraftingUnitType.ACCELERATOR);
    }
}