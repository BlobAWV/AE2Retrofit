package blobawv.ae2retrofit.tile;

import java.io.IOException;
import java.util.EnumSet;
import java.util.List;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.Future;

import com.google.common.collect.ImmutableSet;

import net.minecraft.block.BlockState;
import net.minecraft.inventory.container.ContainerType;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.nbt.ListNBT;
import net.minecraft.network.PacketBuffer;
import net.minecraft.tileentity.TileEntityType;
import net.minecraft.util.Direction;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.items.IItemHandler;

import appeng.api.config.Actionable;
import appeng.api.implementations.IPowerChannelState;
import appeng.api.networking.GridFlags;
import appeng.api.networking.IGrid;
import appeng.api.networking.IGridNode;
import appeng.api.networking.crafting.ICraftingCallback;
import appeng.api.networking.crafting.ICraftingGrid;
import appeng.api.networking.crafting.ICraftingJob;
import appeng.api.networking.crafting.ICraftingLink;
import appeng.api.networking.crafting.ICraftingRequester;
import appeng.api.networking.events.MENetworkEventSubscribe;
import appeng.api.networking.events.MENetworkPowerStatusChange;
import appeng.api.networking.security.IActionSource;
import appeng.api.networking.storage.IStorageGrid;
import appeng.api.networking.ticking.IGridTickable;
import appeng.api.networking.ticking.TickRateModulation;
import appeng.api.networking.ticking.TickingRequest;
import appeng.api.storage.IMEMonitor;
import appeng.api.storage.channels.IItemStorageChannel;
import appeng.api.storage.data.IAEItemStack;
import appeng.api.util.AECableType;
import appeng.api.util.AEPartLocation;
import appeng.api.util.DimensionalCoord;
import appeng.core.Api;
import appeng.crafting.CraftingLink;
import appeng.helpers.IPriorityHost;
import appeng.me.GridAccessException;
import appeng.me.cache.CraftingGridCache;
import appeng.me.helpers.MachineSource;
import appeng.tile.grid.AENetworkInvTileEntity;
import appeng.tile.inventory.AppEngInternalInventory;
import appeng.util.inv.InvOperation;
import appeng.util.item.AEItemStack;

import blobawv.ae2retrofit.block.RequesterBlock;
import blobawv.ae2retrofit.container.RequesterContainer;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

public class RequesterTileEntity extends AENetworkInvTileEntity implements IGridTickable, IPriorityHost, ICraftingRequester, IPowerChannelState {

    public static TileEntityType<RequesterTileEntity> TYPE;
    public static final int SLOTS = 4;

    public final AppEngInternalInventory configInv = new AppEngInternalInventory(this, SLOTS, 1);
    public final long[] targets = new long[SLOTS];
    public final long[] batches = new long[SLOTS];
    public final boolean[] enabled = new boolean[SLOTS];
    public final int[] status = new int[SLOTS]; // 0=OFF, 1=STUCK, 2=PROCESSING, 3=DONE

    private final int[] retryCounts = new int[SLOTS];
    private final long[] nextTryTicks = new long[SLOTS];

    private boolean isCalculating = false;
    private int calculatingSlot = -1;

    private ICraftingLink activeLink = null;
    private int activeSlot = -1;

    private int priority = 0;
    private final IActionSource mySrc = new MachineSource(this);

    private final ConcurrentLinkedQueue<ICraftingJob> finishedJobs = new ConcurrentLinkedQueue<>();
    private boolean isPowered = false;

    public RequesterTileEntity(TileEntityType<?> type) {
        super(type);
        this.getProxy().setFlags(GridFlags.REQUIRE_CHANNEL);
        this.getProxy().setIdlePowerUsage(2.0);
        java.util.Arrays.fill(batches, 64);
    }

    @Override
    public void onReady() {
        super.onReady();
        this.updatePowerState();
    }

    @MENetworkEventSubscribe
    public void onPowerEvent(final MENetworkPowerStatusChange p) {
        this.updatePowerState();
    }

    private void updatePowerState() {
        boolean newState = this.getProxy().isActive();
        if (newState != this.isPowered) {
            this.isPowered = newState;
            if (this.world != null) {
                BlockState state = this.world.getBlockState(this.pos);
                if (state.hasProperty(RequesterBlock.POWERED)) {
                    this.world.setBlockState(this.pos, state.with(RequesterBlock.POWERED, newState), 3);
                }
            }
            this.markForUpdate();
        }
    }

    @Override
    public boolean isPowered() {
        return this.isPowered;
    }

    @Override
    public boolean isActive() {
        return this.isPowered;
    }

    @Override
    protected boolean readFromStream(PacketBuffer data) throws IOException {
        final boolean c = super.readFromStream(data);
        final boolean oldPower = this.isPowered;
        this.isPowered = data.readBoolean();
        return this.isPowered != oldPower || c;
    }

    @Override
    protected void writeToStream(PacketBuffer data) throws IOException {
        super.writeToStream(data);
        data.writeBoolean(this.isPowered);
    }

    @Override
    public void saveChanges() {
        markDirty();
    }

    @Override
    public TickingRequest getTickingRequest(IGridNode node) {
        return new TickingRequest(1, 20, false, false);
    }

    @Override
    public TickRateModulation tickingRequest(IGridNode node, int ticksSinceLastCall) {
        if (this.getProxy().isActive()) {
            processRequests();
        }
        return (isCalculating || activeLink != null) ? TickRateModulation.SLOWER : TickRateModulation.FASTER;
    }

    private void processRequests() {
        for (int i = 0; i < SLOTS; i++) {
            if (!enabled[i] || !this.getProxy().isActive()) {
                status[i] = 0;
                continue;
            }
            if ((isCalculating && calculatingSlot == i) || (activeLink != null && activeSlot == i)) {
                status[i] = 2;
                continue;
            }
            ItemStack item = configInv.getStackInSlot(i);
            if (item.isEmpty()) {
                status[i] = 0;
                continue;
            }
            long stock = getStock(item);
            if (stock >= targets[i]) {
                status[i] = 3;
                continue;
            }
            status[i] = retryCounts[i] > 0 ? 1 : 0;
        }

        if (activeLink != null) {
            if (activeLink.isDone() || activeLink.isCanceled()) {
                activeLink = null;
                retryCounts[activeSlot] = 0;
                nextTryTicks[activeSlot] = 0;
                activeSlot = -1;
            } else {
                return;
            }
        }

        if (!finishedJobs.isEmpty()) {
            ICraftingJob job = finishedJobs.poll();
            isCalculating = false;
            int slot = calculatingSlot;
            calculatingSlot = -1;

            if (job != null && !job.isSimulation()) {
                try {
                    ICraftingGrid cg = this.getProxy().getGrid().getCache(ICraftingGrid.class);
                    activeLink = cg.submitJob(job, this, null, false, mySrc);
                    if (activeLink != null) {
                        activeSlot = slot;
                        markDirty();
                        return;
                    }
                } catch (GridAccessException ignored) {}
            }

            retryCounts[slot]++;
            int delay = 5;
            if (retryCounts[slot] == 2) delay = 15;
            else if (retryCounts[slot] == 3) delay = 60;
            else if (retryCounts[slot] >= 4) delay = 120;
            nextTryTicks[slot] = world.getGameTime() + (delay * 20L);
            markDirty();
        }

        if (isCalculating) return;

        for (int i = 0; i < SLOTS; i++) {
            if (!enabled[i]) continue;
            ItemStack item = configInv.getStackInSlot(i);
            if (item.isEmpty()) continue;
            if (world.getGameTime() < nextTryTicks[i]) continue;

            long stock = getStock(item);
            if (stock < targets[i]) {
                if (startCalculation(i, item, batches[i])) {
                    return;
                } else {
                    retryCounts[i]++;
                    int delay = 5;
                    if (retryCounts[i] == 2) delay = 15;
                    else if (retryCounts[i] == 3) delay = 60;
                    else if (retryCounts[i] >= 4) delay = 120;
                    nextTryTicks[i] = world.getGameTime() + (delay * 20L);
                    markDirty();
                }
            }
        }
    }

    private long getStock(ItemStack stack) {
        try {
            IStorageGrid storage = getProxy().getStorage();
            IMEMonitor<IAEItemStack> inv = storage.getInventory(Api.instance().storage().getStorageChannel(IItemStorageChannel.class));
            IAEItemStack ais = AEItemStack.fromItemStack(stack);
            if (ais == null) return 0;
            ais.setStackSize(Long.MAX_VALUE);
            IAEItemStack result = inv.extractItems(ais, Actionable.SIMULATE, mySrc);
            return result != null ? result.getStackSize() : 0;
        } catch (GridAccessException e) {
            return 0;
        }
    }

    private boolean startCalculation(int slot, ItemStack itemStack, long amount) {
        try {
            IGrid grid = getProxy().getGrid();
            ICraftingGrid cg = grid.getCache(ICraftingGrid.class);

            IAEItemStack request = AEItemStack.fromItemStack(itemStack);
            if (request == null) return false;
            request.setStackSize(amount);

            isCalculating = true;
            calculatingSlot = slot;

            Future<ICraftingJob> future = cg.beginCraftingJob(world, grid, mySrc, request, new ICraftingCallback() {
                @Override
                public void calculationComplete(ICraftingJob job) {
                    finishedJobs.add(job);
                }
            });

            if (future != null && future.isDone() && !future.isCancelled()) {
                ICraftingJob job = future.get();
                if (job != null && !finishedJobs.contains(job)) {
                    finishedJobs.add(job);
                }
            }

            markDirty();
            return true;
        } catch (Exception e) {
            isCalculating = false;
            calculatingSlot = -1;
        }
        return false;
    }

    @Override
    public ImmutableSet<ICraftingLink> getRequestedJobs() {
        return activeLink != null ? ImmutableSet.of(activeLink) : ImmutableSet.of();
    }

    @Override
    public IAEItemStack injectCraftedItems(ICraftingLink link, IAEItemStack items, Actionable mode) {
        try {
            IStorageGrid storage = getProxy().getStorage();
            IMEMonitor<IAEItemStack> inv = storage.getInventory(Api.instance().storage().getStorageChannel(IItemStorageChannel.class));
            return inv.injectItems(items, mode, mySrc);
        } catch (GridAccessException e) {
            return items;
        }
    }

    @Override
    public void jobStateChange(ICraftingLink link) {
        if (link == activeLink) {
            activeLink = null;
            retryCounts[activeSlot] = 0;
            nextTryTicks[activeSlot] = 0;
            activeSlot = -1;
            markDirty();
        }
    }

    @Override
    public void onChangeInventory(IItemHandler inv, int slot, InvOperation mc, ItemStack removed, ItemStack added) {
        if (inv == configInv) {
            markDirty();
            try {
                this.getProxy().getTick().wakeDevice(this.getProxy().getNode());
            } catch (GridAccessException ignored) {}
        }
    }

    @Override
    public IItemHandler getInternalInventory() {
        return configInv;
    }

    @Override
    public void getDrops(World w, BlockPos pos, List<ItemStack> drops) {
    }

    @Override
    public int getPriority() { return priority; }

    @Override
    public void setPriority(int newValue) {
        priority = newValue;
        saveChanges();
    }

    @Override
    public ItemStack getItemStackRepresentation() {
        return new ItemStack(blobawv.ae2retrofit.common.ExtendedRegistryHandler.REQUESTER_ITEM);
    }

    @Override
    public ContainerType<?> getContainerType() {
        return RequesterContainer.TYPE;
    }

    @Override
    public CompoundNBT write(CompoundNBT data) {
        super.write(data);
        data.putInt("priority", priority);
        ListNBT list = new ListNBT();
        for (int i = 0; i < SLOTS; i++) {
            CompoundNBT tag = new CompoundNBT();
            tag.putLong("target", targets[i]);
            tag.putLong("batch", batches[i]);
            tag.putBoolean("enabled", enabled[i]);
            tag.putInt("retry", retryCounts[i]);
            tag.putLong("nextTry", nextTryTicks[i]);
            list.add(tag);
        }
        data.put("configs", list);

        if (activeLink != null) {
            CompoundNBT linkTag = new CompoundNBT();
            activeLink.writeToNBT(linkTag);
            data.put("activeLink", linkTag);
            data.putInt("activeSlot", activeSlot);
        }
        return data;
    }

    @Override
    public void read(BlockState blockState, CompoundNBT data) {
        super.read(blockState, data);
        priority = data.getInt("priority");
        ListNBT list = data.getList("configs", 10);
        for (int i = 0; i < SLOTS; i++) {
            if (i < list.size()) {
                CompoundNBT tag = list.getCompound(i);
                targets[i] = tag.getLong("target");
                batches[i] = tag.getLong("batch");
                enabled[i] = tag.getBoolean("enabled");
                retryCounts[i] = tag.getInt("retry");
                nextTryTicks[i] = tag.getLong("nextTry");
            }
        }

        if (data.contains("activeLink")) {
            activeLink = new CraftingLink(data.getCompound("activeLink"), this);
            activeSlot = data.getInt("activeSlot");

            try {
                ICraftingGrid cg = getProxy().getGrid().getCache(ICraftingGrid.class);
                if (cg instanceof CraftingGridCache) {
                    ((CraftingGridCache) cg).addLink((CraftingLink) activeLink);
                }
            } catch (GridAccessException ignored) {}
        }
    }

    @Override
    public void setOrientation(Direction inForward, Direction inUp) {
        super.setOrientation(inForward, inUp);
        this.getProxy().setValidSides(EnumSet.complementOf(EnumSet.of(inForward)));
        this.markForUpdate();
    }

    @Nonnull
    @Override
    public <T> LazyOptional<T> getCapability(@Nonnull Capability<T> cap, @Nullable Direction side) {
        if (cap == net.minecraftforge.items.CapabilityItemHandler.ITEM_HANDLER_CAPABILITY) {
            return LazyOptional.empty();
        }
        return super.getCapability(cap, side);
    }

    @Override public AECableType getCableConnectionType(AEPartLocation dir) { return AECableType.SMART; }
    @Override public DimensionalCoord getLocation() { return new DimensionalCoord(this); }
    @Override protected IItemHandler getItemHandlerForSide(Direction side) { return null; }
}