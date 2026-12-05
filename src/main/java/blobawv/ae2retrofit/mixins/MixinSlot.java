package blobawv.ae2retrofit.mixins;

import net.minecraft.inventory.container.Slot;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;

import blobawv.ae2retrofit.util.IMutableSlot;

@Mixin(Slot.class)
public abstract class MixinSlot implements IMutableSlot {

    @Shadow @Final @Mutable public int xPos;
    @Shadow @Final @Mutable public int yPos;

    @Override
    public void ae2retrofit$setSlotPosition(int x, int y) {
        this.xPos = x;
        this.yPos = y;
    }
}