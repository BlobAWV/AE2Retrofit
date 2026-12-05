package blobawv.ae2retrofit.client;

import java.util.List;

import blobawv.ae2retrofit.util.IMutableSlot;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.container.Slot;
import net.minecraft.util.text.ITextComponent;

import appeng.client.gui.AEBaseScreen;
import appeng.client.gui.style.ScreenStyle;
import appeng.container.SlotSemantic;

import blobawv.ae2retrofit.container.ExtendedDriveContainer;

public class ExtendedDriveScreen extends AEBaseScreen<ExtendedDriveContainer> {

    private static final int GRID_X = 26;
    private static final int GRID_Y = 25;
    private static final int SPACING = 18;

    public ExtendedDriveScreen(ExtendedDriveContainer container, PlayerInventory inv, ITextComponent title,
                               ScreenStyle style) {
        super(container, inv, title, style);
        widgets.addOpenPriorityButton();
    }

    @Override
    protected void init() {
        super.init();
        final List<Slot> cells = container.getSlots(SlotSemantic.STORAGE_CELL);
        for (int i = 0; i < cells.size() && i < 20; i++) {
            final Slot s = cells.get(i);
            int row;
            int col;
            if (i < 10) {
                row = i / 2;
                col = i % 2;
            } else {
                final int idx = i - 10;
                row = idx / 2;
                col = idx % 2 + 5;
            }
            if (s instanceof IMutableSlot) {
                ((IMutableSlot) s).ae2retrofit$setSlotPosition(
                        GRID_X + col * SPACING,
                        GRID_Y + row * SPACING);
            }
        }
    }
}