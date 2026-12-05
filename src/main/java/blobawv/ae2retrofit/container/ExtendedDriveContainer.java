package blobawv.ae2retrofit.container;

import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.container.ContainerType;

import appeng.container.AEBaseContainer;
import appeng.container.SlotSemantic;
import appeng.container.implementations.ContainerTypeBuilder;
import appeng.container.slot.RestrictedInputSlot;

import blobawv.ae2retrofit.tile.ExtendedDriveTileEntity;

public class ExtendedDriveContainer extends AEBaseContainer {

    public static final ContainerType<ExtendedDriveContainer> TYPE = ContainerTypeBuilder
            .create((id, inv, host) -> new ExtendedDriveContainer(id, inv, host), ExtendedDriveTileEntity.class)
            .build("extended_drive");

    public ExtendedDriveContainer(int id, PlayerInventory ip, ExtendedDriveTileEntity drive) {
        super(TYPE, id, ip, drive);
        for (int i = 0; i < 20; i++) {
            this.addSlot(new RestrictedInputSlot(RestrictedInputSlot.PlacableItemType.STORAGE_CELLS,
                    drive.getInternalInventory(), i), SlotSemantic.STORAGE_CELL);
        }
        this.createPlayerInventorySlots(ip);
    }
}