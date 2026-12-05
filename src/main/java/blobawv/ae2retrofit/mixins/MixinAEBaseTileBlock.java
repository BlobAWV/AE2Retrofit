package blobawv.ae2retrofit.mixins;

import appeng.block.AEBaseTileBlock;
import appeng.util.Platform;
import blobawv.ae2retrofit.common.ExtendedDualRegistryHandler;
import blobawv.ae2retrofit.util.UpgradeSwapContext;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import blobawv.ae2retrofit.common.ExtendedRegistryHandler;
import blobawv.ae2retrofit.ModCompat;

import java.util.List;

@Mixin(AEBaseTileBlock.class)
public abstract class MixinAEBaseTileBlock {


    @Redirect(
            method = "onBlockActivated",
            at = @At(
                    value = "INVOKE",
                    target = "Ljava/lang/String;equals(Ljava/lang/Object;)Z"
            )
    )
    private boolean ae2retrofit$normalizeMemoryCardName(String self, Object other) {
        return ae2retrofit$normalizeName(self).equals(ae2retrofit$normalizeName((String) other));
    }

    private static String ae2retrofit$normalizeName(String name) {
        if (name == null) {
            return "";
        }
        if (name.equals(ExtendedRegistryHandler.PART_ITEM.getTranslationKey())) {
            return ExtendedRegistryHandler.BLOCK.getTranslationKey();
        }
        if (ModCompat.FLUIDCRAFT_PRESENT
                && ExtendedDualRegistryHandler.DUAL_PART_ITEM != null
                && name.equals(ExtendedDualRegistryHandler.DUAL_PART_ITEM.getTranslationKey())) {
            return ExtendedDualRegistryHandler.DUAL_BLOCK.getTranslationKey();
        }
        return name;
    }

    @Redirect(
            method = "onReplaced",
            at = @At(
                    value = "INVOKE",
                    target = "Lappeng/util/Platform;spawnDrops(Lnet/minecraft/world/World;Lnet/minecraft/util/math/BlockPos;Ljava/util/List;)V"
            )
    )
    private void ae2retrofit$suppressSwapDrops(World w, BlockPos pos, List<ItemStack> drops) {
        if (!UpgradeSwapContext.isSwapInProgress()) {
            Platform.spawnDrops(w, pos, drops);
        }
    }
}