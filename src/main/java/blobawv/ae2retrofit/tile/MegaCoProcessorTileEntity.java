package blobawv.ae2retrofit.tile;

import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntityType;

import appeng.tile.crafting.CraftingTileEntity;

import blobawv.ae2retrofit.common.ExtendedRegistryHandler;

public class MegaCoProcessorTileEntity extends CraftingTileEntity {

    public static TileEntityType<MegaCoProcessorTileEntity> TYPE;

    public MegaCoProcessorTileEntity(TileEntityType<?> type) {
        super(type);
    }

    @Override
    protected ItemStack getItemFromTile(Object obj) {
        if (ExtendedRegistryHandler.MEGA_ITEM == null) {
            return super.getItemFromTile(obj);
        }
        return new ItemStack(ExtendedRegistryHandler.MEGA_ITEM);
    }
}