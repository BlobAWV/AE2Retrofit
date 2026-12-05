package blobawv.ae2retrofit.container;

import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.container.ContainerType;

import appeng.container.SlotSemantic;
import appeng.container.guisync.GuiSync;
import appeng.container.implementations.ContainerTypeBuilder;
import appeng.container.implementations.UpgradeableContainer;
import appeng.container.interfaces.IProgressProvider;
import appeng.container.slot.OutputSlot;

import blobawv.ae2retrofit.tile.ExtendedMolecularAssemblerTileEntity;

public class ExtendedMolecularAssemblerContainer extends UpgradeableContainer implements IProgressProvider {

    public static final ContainerType<ExtendedMolecularAssemblerContainer> TYPE = ContainerTypeBuilder
            .create(ExtendedMolecularAssemblerContainer::new, ExtendedMolecularAssemblerTileEntity.class)
            .build("extended_molecular_assembler");

    @GuiSync(10) public int p0 = 0;
    @GuiSync(11) public int p1 = 0;
    @GuiSync(12) public int p2 = 0;
    @GuiSync(13) public int p3 = 0;
    @GuiSync(14) public int p4 = 0;
    @GuiSync(15) public int p5 = 0;
    @GuiSync(16) public int p6 = 0;
    @GuiSync(17) public int p7 = 0;

    public ExtendedMolecularAssemblerContainer(int id, PlayerInventory ip, ExtendedMolecularAssemblerTileEntity te) {
        super(TYPE, id, ip, te);
    }

    private ExtendedMolecularAssemblerTileEntity getTma() {
        return (ExtendedMolecularAssemblerTileEntity) this.getUpgradeable();
    }

    @Override
    protected void setupConfig() {
        ExtendedMolecularAssemblerTileEntity tma = getTma(); // Safe access

        for (int i = 0; i < ExtendedMolecularAssemblerTileEntity.MAX_THREADS; i++) {
            this.addSlot(new PatternDisplaySlot(tma.cores.get(i).patternInv), SlotSemantic.ENCODED_PATTERN);

            this.addSlot(new OutputSlot(tma.cores.get(i).gridInv, 9, null), SlotSemantic.MACHINE_OUTPUT);
        }
        setupUpgrades();
    }

    public int getProgress(int index) {
        switch (index) {
            case 0: return p0;
            case 1: return p1;
            case 2: return p2;
            case 3: return p3;
            case 4: return p4;
            case 5: return p5;
            case 6: return p6;
            case 7: return p7;
            default: return 0;
        }
    }

    @Override
    public void detectAndSendChanges() {
        super.detectAndSendChanges();
        ExtendedMolecularAssemblerTileEntity tma = getTma();
        p0 = tma.getCraftingProgress(0);
        p1 = tma.getCraftingProgress(1);
        p2 = tma.getCraftingProgress(2);
        p3 = tma.getCraftingProgress(3);
        p4 = tma.getCraftingProgress(4);
        p5 = tma.getCraftingProgress(5);
        p6 = tma.getCraftingProgress(6);
        p7 = tma.getCraftingProgress(7);
    }

    @Override protected void loadSettingsFromHost(appeng.api.util.IConfigManager cm) { /* NO-OP */ }
    @Override public int getCurrentProgress() { return p0; }
    @Override public int getMaxProgress() { return 100; }
    @Override protected boolean supportCapacity() { return false; }
    @Override public int availableUpgrades() { return 5; }
}