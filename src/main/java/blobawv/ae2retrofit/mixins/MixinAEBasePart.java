package blobawv.ae2retrofit.mixins;

import appeng.fluids.helper.IFluidInterfaceHost;
import appeng.fluids.util.AEFluidInventory;
import appeng.util.SettingsFrom;
import blobawv.ae2retrofit.ModCompat;
import blobawv.ae2retrofit.common.ExtendedDualRegistryHandler;
import blobawv.ae2retrofit.common.ExtendedRegistryHandler;
import net.minecraft.nbt.CompoundNBT;

import net.minecraftforge.fluids.capability.IFluidHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;

import appeng.me.helpers.AENetworkProxy;
import appeng.parts.AEBasePart;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;


@Mixin(AEBasePart.class)
public abstract class MixinAEBasePart {

    @Redirect(
            method = "readFromNBT",
            at = @At(
                    value = "INVOKE",
                    target = "Lappeng/me/helpers/AENetworkProxy;readFromNBT(Lnet/minecraft/nbt/CompoundNBT;)V"
            ),
            remap = false
    )
    private void ae2retrofit$skipProxyReloadDuringSwap(AENetworkProxy proxy, CompoundNBT data) {
        if (!data.getBoolean("ae2retrofit_swap")) {
            proxy.readFromNBT(data);
        }
    }

    @Redirect(
            method = "useMemoryCard",
            at = @At(
                    value = "INVOKE",
                    target = "Ljava/lang/String;equals(Ljava/lang/Object;)Z"
            ),
            remap = false
    )
    private boolean ae2retrofit$nameEquals(String self, Object other) {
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


    @Inject(method = "downloadSettings", at = @At("RETURN"), cancellable = true, remap = false)
    private void ae2retrofit$addDualFluidSettings(SettingsFrom from, CallbackInfoReturnable<CompoundNBT> cir) {
        if (!(this instanceof IFluidInterfaceHost)) {
            return;
        }
        if (from != SettingsFrom.MEMORY_CARD) {
            return;
        }
        final IFluidInterfaceHost host = (IFluidInterfaceHost) (Object) this;
        final IFluidHandler tank = host.getDualityFluidInterface().getFluidInventoryByName("config");
        if (!(tank instanceof AEFluidInventory)) {
            return;
        }
        CompoundNBT current = cir.getReturnValue();
        if (current == null) {
            current = new CompoundNBT();
        }
        CompoundNBT pattern = current.contains("pattern", 10)
                ? current.getCompound("pattern")
                : new CompoundNBT();
        ((AEFluidInventory) tank).writeToNBT(pattern, "fluid_config");
        current.put("pattern", pattern);
        cir.setReturnValue(current);
    }

    @Inject(method = "uploadSettings", at = @At("RETURN"), remap = false)
    private void ae2retrofit$loadDualFluidSettings(SettingsFrom from, CompoundNBT compound, CallbackInfo ci) {
        if (!(this instanceof IFluidInterfaceHost)) {
            return;
        }
        if (from != SettingsFrom.MEMORY_CARD) {
            return;
        }
        if (!compound.contains("pattern", 10)) {
            return;
        }
        final IFluidInterfaceHost host = (IFluidInterfaceHost) (Object) this;
        final IFluidHandler tank = host.getDualityFluidInterface().getFluidInventoryByName("config");
        if (!(tank instanceof AEFluidInventory)) {
            return;
        }
        final AEFluidInventory target = (AEFluidInventory) tank;
        final AEFluidInventory tmp = new AEFluidInventory(null, target.getSlots());
        tmp.readFromNBT(compound.getCompound("pattern"), "fluid_config");
        for (int x = 0; x < tmp.getSlots(); x++) {
            target.setFluidInSlot(x, tmp.getFluidInSlot(x));
        }
    }
}