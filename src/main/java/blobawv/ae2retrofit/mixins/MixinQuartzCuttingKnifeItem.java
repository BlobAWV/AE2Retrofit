package blobawv.ae2retrofit.mixins;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemUseContext;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ActionResultType;
import net.minecraft.util.Direction;
import net.minecraft.world.World;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import appeng.api.parts.IPart;
import appeng.container.ContainerLocator;
import appeng.container.ContainerOpener;
import appeng.helpers.ICustomNameObject;
import appeng.helpers.IInterfaceHost;
import appeng.items.tools.quartz.QuartzCuttingKnifeItem;
import appeng.parts.AEBasePart;
import appeng.tile.networking.CableBusTileEntity;

import blobawv.ae2retrofit.container.RenameInterfaceContainer;

@Mixin(QuartzCuttingKnifeItem.class)
public abstract class MixinQuartzCuttingKnifeItem {

    @Inject(method = "onItemUse", at = @At("HEAD"), cancellable = true)
    private void ae2retrofit$tryRenameInterface(ItemUseContext context,
                                                CallbackInfoReturnable<ActionResultType> cir) {
        final PlayerEntity player = context.getPlayer();
        final World w = context.getWorld();
        if (player == null || !player.isSneaking()) {
            return;
        }

        final TileEntity te = w.getTileEntity(context.getPos());
        if (te == null) {
            return;
        }

        IInterfaceHost host = null;
        AEBasePart partHost = null;

        if (te instanceof IInterfaceHost && te instanceof ICustomNameObject) {
            host = (IInterfaceHost) te;
        } else if (te instanceof CableBusTileEntity) {
            final CableBusTileEntity cable = (CableBusTileEntity) te;
            final Direction face = context.getFace();
            IPart part = cable.getPart(face);
            if (part == null) {
                part = cable.getPart(face.getOpposite());
            }
            if (part instanceof IInterfaceHost && part instanceof ICustomNameObject && part instanceof AEBasePart) {
                host = (IInterfaceHost) part;
                partHost = (AEBasePart) part;
            }
        }

        if (host == null) {
            return;
        }

        if (!w.isRemote()) {
            final ContainerLocator locator;
            if (partHost != null) {
                locator = ContainerLocator.forPart(partHost);
            } else {
                locator = ContainerLocator.forTileEntitySide(te, context.getFace());
            }
            ContainerOpener.openContainer(RenameInterfaceContainer.TYPE, player, locator);
        }
        cir.setReturnValue(ActionResultType.func_233537_a_(w.isRemote()));
    }
}