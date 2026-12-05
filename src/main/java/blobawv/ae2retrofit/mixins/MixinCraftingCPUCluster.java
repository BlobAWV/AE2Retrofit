package blobawv.ae2retrofit.mixins;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import appeng.me.cluster.implementations.CraftingCPUCluster;
import appeng.tile.crafting.CraftingTileEntity;

import blobawv.ae2retrofit.tile.MegaCoProcessorTileEntity;

@Mixin(CraftingCPUCluster.class)
public abstract class MixinCraftingCPUCluster {

    @Shadow(remap = false)
    private int accelerator;

    @Inject(method = "addTile", at = @At("TAIL"), remap = false)
    private void ae2retrofit$boostMegaCoProcessor(CraftingTileEntity te, CallbackInfo ci) {
        if (te instanceof MegaCoProcessorTileEntity) {
            this.accelerator += 7;
        }
    }
}