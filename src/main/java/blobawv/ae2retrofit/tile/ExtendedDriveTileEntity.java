package blobawv.ae2retrofit.tile;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.EnumSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

import net.minecraft.block.BlockState;
import net.minecraft.inventory.container.ContainerType;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.network.PacketBuffer;
import net.minecraft.tileentity.TileEntityType;
import net.minecraft.util.Direction;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.model.data.IModelData;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.registries.ForgeRegistries;

import appeng.api.implementations.tiles.IChestOrDrive;
import appeng.api.networking.GridFlags;
import appeng.api.networking.events.MENetworkCellArrayUpdate;
import appeng.api.networking.events.MENetworkChannelsChanged;
import appeng.api.networking.events.MENetworkEventSubscribe;
import appeng.api.networking.events.MENetworkPowerStatusChange;
import appeng.api.networking.security.IActionSource;
import appeng.api.networking.storage.IStorageGrid;
import appeng.api.storage.IMEInventoryHandler;
import appeng.api.storage.IStorageChannel;
import appeng.api.storage.cells.CellState;
import appeng.api.storage.cells.ICellHandler;
import appeng.api.storage.cells.ICellInventory;
import appeng.api.storage.cells.ICellInventoryHandler;
import appeng.api.storage.data.IAEItemStack;
import appeng.api.storage.data.IAEStack;
import appeng.api.util.AECableType;
import appeng.api.util.AEPartLocation;
import appeng.api.util.DimensionalCoord;
import appeng.block.storage.DriveSlotsState;
import appeng.client.render.model.DriveModelData;
import appeng.core.Api;
import appeng.core.sync.BasePacket;
import appeng.helpers.IPriorityHost;
import appeng.me.GridAccessException;
import appeng.me.helpers.MachineSource;
import appeng.me.storage.DriveWatcher;
import appeng.tile.grid.AENetworkInvTileEntity;
import appeng.tile.inventory.AppEngCellInventory;
import appeng.util.Platform;
import appeng.util.inv.InvOperation;
import appeng.util.inv.filter.IAEItemFilter;

import blobawv.ae2retrofit.container.ExtendedDriveContainer;

public class ExtendedDriveTileEntity extends AENetworkInvTileEntity implements IChestOrDrive, IPriorityHost {

    public static TileEntityType<ExtendedDriveTileEntity> TYPE;

    private static final long BIT_POWER_MASK = Long.MIN_VALUE;
    private static final long BIT_STATE_MASK = 0x0FFFFFFFFFFFFFFFL;

    private static final long BIT_CELL_STATE_MASK = 0b111L;
    private static final int BIT_CELL_STATE_BITS = 3;

    private final AppEngCellInventory inv = new AppEngCellInventory(this, 20);
    private final ICellHandler[] handlersBySlot = new ICellHandler[20];
    private final DriveWatcher<IAEItemStack>[] invBySlot = new DriveWatcher[20];
    private final IActionSource mySrc;
    private boolean isCached = false;
    private Map<IStorageChannel<? extends IAEStack<?>>, List<IMEInventoryHandler>> inventoryHandlers;
    private int priority = 0;
    private boolean wasActive = false;
    private final Item[] cellItems = new Item[20];

    private long state = 0L;

    public ExtendedDriveTileEntity(TileEntityType<?> type) {
        super(type);
        this.mySrc = new MachineSource(this);
        this.getProxy().setFlags(GridFlags.REQUIRE_CHANNEL);
        this.inv.setFilter(new CellValidInventoryFilter());
        this.inventoryHandlers = new IdentityHashMap<>();
    }

    @Override
    public void setOrientation(Direction inForward, Direction inUp) {
        super.setOrientation(inForward, inUp);
        this.getProxy().setValidSides(EnumSet.complementOf(EnumSet.of(inForward, inForward.getOpposite())));
        this.markForUpdate();
    }

    @Override
    protected void writeToStream(PacketBuffer data) throws IOException {
        super.writeToStream(data);
        long newState = 0L;
        if (this.getProxy().isActive()) newState |= BIT_POWER_MASK;
        for (int x = 0; x < this.getCellCount(); x++) {
            newState |= ((long) this.getCellStatus(x).ordinal()) << (BIT_CELL_STATE_BITS * x);
        }
        data.writeLong(newState);
        writeCellItemIds(data);
    }

    private void writeCellItemIds(PacketBuffer data) {
        List<ResourceLocation> cellItemIds = new ArrayList<>(getCellCount());
        byte[] bm = new byte[getCellCount()];
        for (int x = 0; x < getCellCount(); x++) {
            Item item = getCellItem(x);
            if (item != null && item.getRegistryName() != null) {
                ResourceLocation itemId = item.getRegistryName();
                int idx = cellItemIds.indexOf(itemId);
                if (idx == -1) {
                    cellItemIds.add(itemId);
                    bm[x] = (byte) cellItemIds.size();
                } else {
                    bm[x] = (byte) (1 + idx);
                }
            }
        }
        data.writeByte(cellItemIds.size());
        for (ResourceLocation id : cellItemIds) data.writeResourceLocation(id);
        for (int i = 0; i < getCellCount(); i++) data.writeByte(bm[i]);
    }

    @Override
    protected boolean readFromStream(PacketBuffer data) throws IOException {
        boolean c = super.readFromStream(data);
        final long oldState = this.state;
        this.state = data.readLong();
        c |= this.readCellItemIDs(data);
        return (this.state & BIT_STATE_MASK) != (oldState & BIT_STATE_MASK) || c;
    }

    private boolean readCellItemIDs(PacketBuffer data) {
        int uniqueStrCount = data.readByte();
        String[] uniqueStrs = new String[uniqueStrCount];
        for (int i = 0; i < uniqueStrCount; i++) uniqueStrs[i] = data.readString(BasePacket.MAX_STRING_LENGTH);

        boolean changed = false;
        for (int i = 0; i < getCellCount(); i++) {
            byte idx = data.readByte();
            Item item = null;
            if (idx > 0) {
                --idx;
                item = ForgeRegistries.ITEMS.getValue(new ResourceLocation(uniqueStrs[idx]));
            }
            if (cellItems[i] != item) {
                changed = true;
                cellItems[i] = item;
            }
        }
        return changed;
    }

    @Override public int getCellCount() { return 20; }

    @Nullable
    @Override
    public Item getCellItem(int slot) {
        if (world == null || world.isRemote) return cellItems[slot];
        ItemStack stackInSlot = inv.getStackInSlot(slot);
        return !stackInSlot.isEmpty() ? stackInSlot.getItem() : null;
    }

    @Override
    public CellState getCellStatus(int slot) {
        if (isRemote()) {
            return CellState.values()[(int) (this.state >> slot * BIT_CELL_STATE_BITS & BIT_CELL_STATE_MASK)];
        }
        final DriveWatcher handler = this.invBySlot[slot];
        return handler == null ? CellState.ABSENT : handler.getStatus();
    }

    @Override
    public boolean isPowered() {
        if (isRemote()) return (this.state & BIT_POWER_MASK) == BIT_POWER_MASK;
        return this.getProxy().isActive();
    }

    @Override public boolean isCellBlinking(int slot) { return false; }

    @Override
    public void read(BlockState blockState, CompoundNBT data) {
        super.read(blockState, data);
        this.isCached = false;
        this.priority = data.getInt("priority");
    }

    @Override
    public CompoundNBT write(CompoundNBT data) {
        super.write(data);
        data.putInt("priority", this.priority);
        return data;
    }

    @MENetworkEventSubscribe public void powerRender(MENetworkPowerStatusChange c) { this.recalculateDisplay(); }

    private void recalculateDisplay() {
        final boolean currentActive = this.getProxy().isActive();
        long newState = 0L;
        if (currentActive) newState |= BIT_POWER_MASK;
        if (this.wasActive != currentActive) {
            this.wasActive = currentActive;
            try { this.getProxy().getGrid().postEvent(new MENetworkCellArrayUpdate()); }
            catch (final GridAccessException e) { /* :P */ }
        }
        for (int x = 0; x < this.getCellCount(); x++) {
            newState |= ((long) this.getCellStatus(x).ordinal()) << (BIT_CELL_STATE_BITS * x);
        }
        if (newState != this.state) {
            this.state = newState;
            this.markForUpdate();
        }
    }

    @MENetworkEventSubscribe public void channelRender(MENetworkChannelsChanged c) { this.recalculateDisplay(); }

    @Override public AECableType getCableConnectionType(AEPartLocation dir) { return AECableType.SMART; }
    @Override public DimensionalCoord getLocation() { return new DimensionalCoord(this); }
    @Override public IItemHandler getInternalInventory() { return this.inv; }

    @Override
    public void onChangeInventory(IItemHandler inv, int slot, InvOperation mc, ItemStack removed, ItemStack added) {
        if (this.isCached) {
            this.isCached = false;
            this.updateState();
        }
        try {
            this.getProxy().getGrid().postEvent(new MENetworkCellArrayUpdate());
            final IStorageGrid gs = this.getProxy().getStorage();
            Platform.postChanges(gs, removed, added, this.mySrc);
        } catch (final GridAccessException ignored) { /* :P */ }
        this.markForUpdate();
    }

    private void updateState() {
        if (this.isCached) return;
        final Collection<IStorageChannel<? extends IAEStack<?>>> storageChannels = Api.instance().storage().storageChannels();
        storageChannels.forEach(ch -> this.inventoryHandlers.put(ch, new ArrayList<>(getCellCount())));
        double power = 2.0;
        for (int x = 0; x < this.inv.getSlots(); x++) {
            final ItemStack is = this.inv.getStackInSlot(x);
            this.invBySlot[x] = null;
            this.handlersBySlot[x] = null;
            if (is.isEmpty()) continue;
            this.handlersBySlot[x] = Api.instance().registries().cell().getHandler(is);
            if (this.handlersBySlot[x] == null) continue;
            for (IStorageChannel<? extends IAEStack<?>> channel : storageChannels) {
                ICellInventoryHandler cell = this.handlersBySlot[x].getCellInventory(is, this, channel);
                if (cell != null) {
                    this.inv.setHandler(x, cell);
                    power += this.handlersBySlot[x].cellIdleDrain(is, cell);
                    final DriveWatcher<IAEItemStack> ih = new DriveWatcher(cell, is, this.handlersBySlot[x], this);
                    ih.setPriority(this.priority);
                    this.invBySlot[x] = ih;
                    this.inventoryHandlers.get(channel).add(ih);
                    break;
                }
            }
        }
        this.getProxy().setIdlePowerUsage(power);
        this.isCached = true;
    }

    @Override public void onReady() { super.onReady(); this.updateState(); }

    @Override
    public List<IMEInventoryHandler> getCellArray(IStorageChannel channel) {
        if (!this.getProxy().isActive()) return Collections.emptyList();
        this.updateState();
        return this.inventoryHandlers.get(channel);
    }

    @Override public int getPriority() { return this.priority; }

    @Override
    public void setPriority(int newValue) {
        this.priority = newValue;
        this.saveChanges();
        this.isCached = false;
        this.updateState();
        try { this.getProxy().getGrid().postEvent(new MENetworkCellArrayUpdate()); }
        catch (final GridAccessException e) { /* :P */ }
    }

    @Override public void blinkCell(int slot) { this.recalculateDisplay(); }
    @Override public void saveChanges(ICellInventory<?> cellInventory) { this.world.markChunkDirty(this.pos, this); }

    private class CellValidInventoryFilter implements IAEItemFilter {
        @Override public boolean allowExtract(IItemHandler inv, int slot, int amount) { return true; }
        @Override
        public boolean allowInsert(IItemHandler inv, int slot, ItemStack stack) {
            return !stack.isEmpty() && Api.instance().registries().cell().isCellHandled(stack);
        }
    }

    @Override
    public ItemStack getItemStackRepresentation() {
        return new ItemStack(blobawv.ae2retrofit.common.ExtendedRegistryHandler.EXTENDED_DRIVE_ITEM);
    }

    @Nonnull
    @Override
    public IModelData getModelData() {
        return new DriveModelData(getUp(), getForward(), DriveSlotsState.fromChestOrDrive(this));
    }

    @Override public ContainerType<?> getContainerType() { return ExtendedDriveContainer.TYPE; }
}