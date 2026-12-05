package blobawv.ae2retrofit.container;

import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.container.ContainerType;

import appeng.container.AEBaseContainer;
import appeng.container.SlotSemantic;
import appeng.container.guisync.GuiSync;
import appeng.container.implementations.ContainerTypeBuilder;
import appeng.container.slot.FakeSlot;
import appeng.me.GridAccessException;

import blobawv.ae2retrofit.tile.RequesterTileEntity;
import net.minecraft.item.ItemStack;

public class RequesterContainer extends AEBaseContainer {

    public static final ContainerType<RequesterContainer> TYPE = ContainerTypeBuilder
            .create(RequesterContainer::new, RequesterTileEntity.class)
            .build("requester");

    private final RequesterTileEntity tma;

    @GuiSync(10) public long target0;
    @GuiSync(11) public long target1;
    @GuiSync(12) public long target2;
    @GuiSync(13) public long target3;

    @GuiSync(14) public long batch0;
    @GuiSync(15) public long batch1;
    @GuiSync(16) public long batch2;
    @GuiSync(17) public long batch3;

    @GuiSync(18) public boolean enabled0;
    @GuiSync(19) public boolean enabled1;
    @GuiSync(20) public boolean enabled2;
    @GuiSync(21) public boolean enabled3;

    @GuiSync(22) public int status0;
    @GuiSync(23) public int status1;
    @GuiSync(24) public int status2;
    @GuiSync(25) public int status3;

    public RequesterContainer(int id, PlayerInventory ip, RequesterTileEntity te) {
        super(TYPE, id, ip, te);
        this.tma = te;

        for (int i = 0; i < 4; i++) {
            this.addSlot(new FakeSlot(tma.configInv, i) {
                @Override
                public void putStack(ItemStack stack) {
                    if (!stack.isEmpty()) {
                        stack = stack.copy();
                        stack.setCount(1);
                    }
                    super.putStack(stack);
                }
            }, SlotSemantic.CONFIG);
        }
        this.createPlayerInventorySlots(ip);

        for (int i = 0; i < 4; i++) {
            final int idx = i;
            registerClientAction("target_" + i, Long.class, val -> {
                tma.targets[idx] = (Long) val;
                tma.markDirty();
                try { tma.getProxy().getTick().wakeDevice(tma.getProxy().getNode()); } catch (GridAccessException ignored) {}
            });
            registerClientAction("batch_" + i, Long.class, val -> {
                tma.batches[idx] = (Long) val;
                tma.markDirty();
                try { tma.getProxy().getTick().wakeDevice(tma.getProxy().getNode()); } catch (GridAccessException ignored) {}
            });
            registerClientAction("enabled_" + i, Boolean.class, val -> {
                tma.enabled[idx] = (Boolean) val;
                tma.markDirty();
                try { tma.getProxy().getTick().wakeDevice(tma.getProxy().getNode()); } catch (GridAccessException ignored) {}
            });
        }
    }

    @Override
    public void detectAndSendChanges() {
        super.detectAndSendChanges();
        target0 = tma.targets[0]; target1 = tma.targets[1]; target2 = tma.targets[2]; target3 = tma.targets[3];
        batch0 = tma.batches[0]; batch1 = tma.batches[1]; batch2 = tma.batches[2]; batch3 = tma.batches[3];
        enabled0 = tma.enabled[0]; enabled1 = tma.enabled[1]; enabled2 = tma.enabled[2]; enabled3 = tma.enabled[3];
        status0 = tma.status[0]; status1 = tma.status[1]; status2 = tma.status[2]; status3 = tma.status[3];
    }

    public void updateTarget(int index, long value) {
        if (isClient()) sendClientAction("target_" + index, value);
    }

    public void updateBatch(int index, long value) {
        if (isClient()) sendClientAction("batch_" + index, value);
    }

    public void updateEnabled(int index, boolean value) {
        if (isClient()) sendClientAction("enabled_" + index, value);
    }

    public long getTarget(int index) {
        switch (index) {
            case 0: return target0;
            case 1: return target1;
            case 2: return target2;
            case 3: return target3;
            default: return 0;
        }
    }

    public long getBatch(int index) {
        switch (index) {
            case 0: return batch0;
            case 1: return batch1;
            case 2: return batch2;
            case 3: return batch3;
            default: return 64;
        }
    }

    public boolean getEnabled(int index) {
        switch (index) {
            case 0: return enabled0;
            case 1: return enabled1;
            case 2: return enabled2;
            case 3: return enabled3;
            default: return false;
        }
    }

    public int getStatus(int index) {
        switch (index) {
            case 0: return status0;
            case 1: return status1;
            case 2: return status2;
            case 3: return status3;
            default: return 0;
        }
    }
}