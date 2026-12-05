package blobawv.ae2retrofit.container;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraftforge.items.IItemHandler;

import appeng.client.gui.Icon;
import appeng.container.slot.AppEngSlot;

public class PatternDisplaySlot extends AppEngSlot {

    public PatternDisplaySlot(IItemHandler inv) {
        super(inv, 0);
        this.setIcon(Icon.BACKGROUND_ENCODED_PATTERN);
    }

    @Override public boolean isItemValid(ItemStack stack) { return false; }
    @Override public boolean canTakeStack(PlayerEntity player) { return false; }
    @Override public int getSlotStackLimit() { return 0; }
    @Override public boolean isSameInventory(net.minecraft.inventory.container.Slot other) { return false; }
    @Override public boolean renderIconWithItem() { return true; }
}