package blobawv.ae2retrofit.tile;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.block.BlockState;
import net.minecraft.inventory.CraftingInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.nbt.ListNBT;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityType;
import net.minecraft.util.Direction;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.server.ServerWorld;
import net.minecraftforge.fml.hooks.BasicEventHooks;
import net.minecraftforge.items.IItemHandler;

import appeng.api.config.Actionable;
import appeng.api.config.PowerMultiplier;
import appeng.api.config.Upgrades;
import appeng.api.networking.IGridNode;
import appeng.api.networking.crafting.ICraftingPatternDetails;
import appeng.api.networking.ticking.TickRateModulation;
import appeng.api.networking.ticking.TickingRequest;
import appeng.api.storage.data.IAEItemStack;
import appeng.api.util.AEPartLocation;
import appeng.container.ContainerNull;
import appeng.core.Api;
import appeng.core.sync.network.NetworkHandler;
import appeng.core.sync.network.TargetPoint;
import appeng.core.sync.packets.AssemblerAnimationPacket;
import appeng.items.misc.EncodedPatternItem;
import appeng.me.GridAccessException;
import appeng.tile.crafting.MolecularAssemblerTileEntity;
import appeng.tile.inventory.AppEngInternalInventory;
import appeng.util.InventoryAdaptor;
import appeng.util.Platform;
import appeng.util.helpers.ItemHandlerUtil;
import appeng.util.inv.InvOperation;
import appeng.util.inv.WrapperChainedItemHandler;
import appeng.util.inv.WrapperFilteredItemHandler;
import appeng.util.inv.filter.IAEItemFilter;
import appeng.util.item.AEItemStack;

public class ExtendedMolecularAssemblerTileEntity extends MolecularAssemblerTileEntity {

    public static TileEntityType<ExtendedMolecularAssemblerTileEntity> TYPE;
    public static final int MAX_THREADS = 8;

    public final List<AssemblerCore> cores = new ArrayList<>();
    private final IItemHandler combinedInv;
    private final IItemHandler externalInv;
    private boolean isAwake = false;

    public ExtendedMolecularAssemblerTileEntity(TileEntityType<?> type) {
        super(type);

        IItemHandler[] internalHandlers = new IItemHandler[MAX_THREADS];
        IItemHandler[] externalHandlers = new IItemHandler[MAX_THREADS];

        for (int i = 0; i < MAX_THREADS; i++) {
            AssemblerCore core = new AssemblerCore(this);
            cores.add(core);
            internalHandlers[i] = core.internalInv;
            externalHandlers[i] = core.gridInvExt;
        }

        this.combinedInv = new WrapperChainedItemHandler(internalHandlers);
        this.externalInv = new WrapperChainedItemHandler(externalHandlers);
    }

    @Override
    public boolean pushPattern(ICraftingPatternDetails patternDetails, CraftingInventory table, Direction where) {
        for (AssemblerCore core : cores) {
            if (core.pushPattern(patternDetails, table, where)) {
                this.updateSleepiness();
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean acceptsPlans() {
        return true;
    }

    @Override
    public TickingRequest getTickingRequest(IGridNode node) {
        for (AssemblerCore core : cores) {
            core.recalculatePlan();
        }
        this.updateSleepiness();
        return new TickingRequest(1, 1, !this.isAwake, false);
    }

    @Override
    public TickRateModulation tickingRequest(IGridNode node, int ticksSinceLastCall) {
        boolean anyAwake = false;
        for (AssemblerCore core : cores) {
            if (core.tick(ticksSinceLastCall)) anyAwake = true;
        }
        this.isAwake = anyAwake;
        return anyAwake ? TickRateModulation.FASTER : TickRateModulation.SLEEP;
    }

    private void updateSleepiness() {
        final boolean wasEnabled = this.isAwake;
        this.isAwake = false;
        for (AssemblerCore core : cores) {
            if (core.myPlan != null || !core.gridInv.getStackInSlot(9).isEmpty()) {
                this.isAwake = true;
                break;
            }
        }
        if (wasEnabled != this.isAwake) {
            try {
                if (this.isAwake) this.getProxy().getTick().wakeDevice(this.getProxy().getNode());
                else this.getProxy().getTick().sleepDevice(this.getProxy().getNode());
            } catch (final GridAccessException e) { }
        }
    }

    public int getCraftingProgress(int threadIndex) {
        return (int) cores.get(threadIndex).progress;
    }

    @Override
    public CompoundNBT write(CompoundNBT data) {
        super.write(data);
        ListNBT list = new ListNBT();
        for (AssemblerCore core : cores) {
            CompoundNBT coreTag = new CompoundNBT();
            if (core.forcePlan && core.myPlan != null) {
                final ItemStack pattern = core.myPlan.getPattern();
                if (!pattern.isEmpty()) {
                    final CompoundNBT compound = new CompoundNBT();
                    pattern.write(compound);
                    coreTag.put("myPlan", compound);
                    coreTag.putInt("pushDirection", core.pushDirection.ordinal());
                    coreTag.putDouble("progress", core.progress);
                }
            }
            list.add(coreTag);
        }
        data.put("cores", list);
        return data;
    }

    @Override
    public void read(BlockState blockState, CompoundNBT data) {
        super.read(blockState, data);
        ListNBT list = data.getList("cores", 10);
        for (int i = 0; i < MAX_THREADS; i++) {
            AssemblerCore core = cores.get(i);
            if (i < list.size()) {
                CompoundNBT coreTag = list.getCompound(i);
                if (coreTag.contains("myPlan")) {
                    final ItemStack myPat = ItemStack.read(coreTag.getCompound("myPlan"));
                    if (!myPat.isEmpty() && myPat.getItem() instanceof EncodedPatternItem) {
                        final ICraftingPatternDetails ph = Api.instance().crafting().decodePattern(myPat, this.getWorld());
                        if (ph != null && ph.isCraftable()) {
                            core.forcePlan = true;
                            core.myPlan = ph;
                            core.pushDirection = AEPartLocation.fromOrdinal(coreTag.getInt("pushDirection"));
                            core.progress = coreTag.getDouble("progress");
                        }
                    }
                }
            }
        }
    }

    @Override
    public void getDrops(World w, BlockPos pos, List<ItemStack> drops) {
        for (AssemblerCore core : cores) {
            core.patternInv.setStackInSlot(0, ItemStack.EMPTY);
        }
        super.getDrops(w, pos, drops);
    }

    @Override
    public IItemHandler getInventoryByName(final String name) {
        if (name.equals(INVENTORY_MAIN)) return this.externalInv;
        return super.getInventoryByName(name);
    }

    @Override
    public IItemHandler getInternalInventory() { return this.combinedInv; }

    @Override
    protected IItemHandler getItemHandlerForSide(Direction side) { return this.externalInv; }

    @Override
    public void onChangeInventory(IItemHandler inv, int slot, InvOperation mc, ItemStack removed, ItemStack added) {
        for (AssemblerCore core : cores) {
            if (inv == core.gridInv || inv == core.patternInv) core.recalculatePlan();
        }
    }

    public static class AssemblerCore {
        private final ExtendedMolecularAssemblerTileEntity host;
        public final CraftingInventory craftingInv;
        public final AppEngInternalInventory gridInv;
        public final AppEngInternalInventory patternInv;
        public final IItemHandler gridInvExt;
        public final IItemHandler internalInv;

        public ICraftingPatternDetails myPlan = null;
        public ItemStack myPattern = ItemStack.EMPTY;
        public double progress = 0;
        public AEPartLocation pushDirection = AEPartLocation.INTERNAL;
        public boolean forcePlan = false;
        public boolean reboot = true;
        private boolean updating = false;

        public AssemblerCore(ExtendedMolecularAssemblerTileEntity host) {
            this.host = host;
            this.craftingInv = new CraftingInventory(new ContainerNull(), 3, 3);
            this.gridInv = new AppEngInternalInventory(host, 9 + 1, 1);
            this.patternInv = new AppEngInternalInventory(host, 1, 1);
            this.gridInvExt = new WrapperFilteredItemHandler(this.gridInv, new CraftingGridFilter());
            this.internalInv = new WrapperChainedItemHandler(this.gridInv, this.patternInv);
        }

        public boolean pushPattern(ICraftingPatternDetails patternDetails, CraftingInventory table, Direction where) {
            if (this.myPattern.isEmpty() && this.myPlan == null) {
                boolean isEmpty = ItemHandlerUtil.isEmpty(this.gridInv) && ItemHandlerUtil.isEmpty(this.patternInv);
                if (isEmpty && patternDetails.isCraftable()) {
                    this.forcePlan = true;
                    this.myPlan = patternDetails;
                    this.pushDirection = AEPartLocation.fromFacing(where);
                    this.patternInv.setStackInSlot(0, patternDetails.getPattern().copy());
                    for (int x = 0; x < table.getSizeInventory(); x++) {
                        this.gridInv.setStackInSlot(x, table.getStackInSlot(x));
                    }
                    this.host.saveChanges();
                    return true;
                }
            }
            return false;
        }

        public void recalculatePlan() {
            if (updating) return;
            updating = true;
            try {
                this.reboot = true;
                if (this.forcePlan) return;
                final ItemStack is = this.patternInv.getStackInSlot(0);
                if (!is.isEmpty() && is.getItem() instanceof EncodedPatternItem) {
                    if (!ItemStack.areItemsEqual(is, this.myPattern)) {
                        final ICraftingPatternDetails ph = Api.instance().crafting().decodePattern(is, this.host.getWorld());
                        if (ph != null && ph.isCraftable()) {
                            this.progress = 0;
                            this.myPattern = is;
                            this.myPlan = ph;
                        }
                    }
                } else {
                    this.progress = 0;
                    this.forcePlan = false;
                    this.myPlan = null;
                    this.myPattern = ItemStack.EMPTY;
                    this.pushDirection = AEPartLocation.INTERNAL;
                    this.ejectHeldItems();
                }
            } finally {
                updating = false;
            }
        }

        public void ejectHeldItems() {
            if (this.gridInv.getStackInSlot(9).isEmpty()) {
                for (int x = 0; x < 9; x++) {
                    final ItemStack is = this.gridInv.getStackInSlot(x);
                    if (!is.isEmpty() && (this.myPlan == null || !this.myPlan.isValidItemForSlot(x, is, this.host.getWorld()))) {
                        this.gridInv.setStackInSlot(9, is);
                        this.gridInv.setStackInSlot(x, ItemStack.EMPTY);
                        this.host.saveChanges();
                        return;
                    }
                }
            }
        }

        public void pushOut(ItemStack output) {
            if (this.pushDirection == AEPartLocation.INTERNAL) {
                for (final Direction d : Direction.values()) output = this.pushTo(output, d);
            } else {
                output = this.pushTo(output, this.pushDirection.getFacing());
            }
            if (output.isEmpty() && this.forcePlan) {
                this.forcePlan = false;
                this.recalculatePlan();
            }
            this.gridInv.setStackInSlot(9, output);
        }

        private ItemStack pushTo(ItemStack output, final Direction d) {
            if (output.isEmpty()) return output;
            final TileEntity te = this.host.getWorld().getTileEntity(this.host.getPos().offset(d));
            if (te == null) return output;
            final InventoryAdaptor adaptor = InventoryAdaptor.getAdaptor(te, d.getOpposite());
            if (adaptor == null) return output;
            final int size = output.getCount();
            output = adaptor.addItems(output);
            if (size != (output.isEmpty() ? 0 : output.getCount())) this.host.saveChanges();
            return output;
        }

        public boolean tick(int ticksSinceLastCall) {
            if (!this.gridInv.getStackInSlot(9).isEmpty()) {
                this.pushOut(this.gridInv.getStackInSlot(9));
                if (this.gridInv.getStackInSlot(9).isEmpty()) this.host.saveChanges();
                this.ejectHeldItems();
                this.progress = 0;
                return true;
            }

            if (this.myPlan == null) {
                return false;
            }

            if (this.reboot) ticksSinceLastCall = 1;
            this.reboot = false;

            int speed = 10;
            switch (this.host.getInstalledUpgrades(Upgrades.SPEED)) {
                case 0: this.progress += this.userPower(ticksSinceLastCall, speed = 10, 1.0); break;
                case 1: this.progress += this.userPower(ticksSinceLastCall, speed = 13, 1.3); break;
                case 2: this.progress += this.userPower(ticksSinceLastCall, speed = 17, 1.7); break;
                case 3: this.progress += this.userPower(ticksSinceLastCall, speed = 20, 2.0); break;
                case 4: this.progress += this.userPower(ticksSinceLastCall, speed = 25, 2.5); break;
                case 5: this.progress += this.userPower(ticksSinceLastCall, speed = 50, 5.0); break;
            }

            if (this.progress >= 100) {
                for (int x = 0; x < this.craftingInv.getSizeInventory(); x++) {
                    this.craftingInv.setInventorySlotContents(x, this.gridInv.getStackInSlot(x));
                }
                this.progress = 0;
                final ItemStack output = this.myPlan.getOutput(this.craftingInv, this.host.getWorld());

                if (!output.isEmpty()) {
                    BasicEventHooks.firePlayerCraftingEvent(Platform.getPlayer((ServerWorld) this.host.getWorld()), output, this.craftingInv);
                    this.pushOut(output.copy());
                    for (int x = 0; x < this.craftingInv.getSizeInventory(); x++) {
                        this.gridInv.setStackInSlot(x, Platform.getContainerItem(this.craftingInv.getStackInSlot(x)));
                    }
                    if (this.forcePlan) {
                        this.forcePlan = false;
                        this.myPlan = null;
                        this.pushDirection = AEPartLocation.INTERNAL;
                        this.patternInv.setStackInSlot(0, ItemStack.EMPTY);
                    }
                    this.ejectHeldItems();
                    final IAEItemStack item = AEItemStack.fromItemStack(output);
                    if (item != null) {
                        final TargetPoint where = new TargetPoint(this.host.getPos().getX(), this.host.getPos().getY(), this.host.getPos().getZ(), 32, this.host.getWorld());
                        NetworkHandler.instance().sendToAllAround(new AssemblerAnimationPacket(this.host.getPos(), (byte) speed, item), where);
                    }
                    this.host.saveChanges();
                    return true;
                } else {
                    this.forcePlan = false;
                    this.myPlan = null;
                    this.pushDirection = AEPartLocation.INTERNAL;
                    this.patternInv.setStackInSlot(0, ItemStack.EMPTY);
                    this.ejectHeldItems();
                    this.host.saveChanges();
                }
            }
            return true;
        }

        private int userPower(int ticksPassed, int bonusValue, double acceleratorTax) {
            try {
                return (int) (this.host.getProxy().getEnergy().extractAEPower(ticksPassed * bonusValue * acceleratorTax, Actionable.MODULATE, PowerMultiplier.CONFIG) / acceleratorTax);
            } catch (final GridAccessException e) { return 0; }
        }

        private static class CraftingGridFilter implements IAEItemFilter {
            @Override public boolean allowExtract(IItemHandler inv, int slot, int amount) { return slot == 9; }
            @Override public boolean allowInsert(IItemHandler inv, int slot, ItemStack stack) { return false; }
        }
    }
}