package blobawv.ae2retrofit.client;

import java.util.List;

import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.container.Slot;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.StringTextComponent;

import appeng.client.gui.implementations.UpgradeableScreen;
import appeng.client.gui.style.ScreenStyle;
import appeng.client.gui.widgets.ProgressBar;
import appeng.container.SlotSemantic;
import appeng.container.interfaces.IProgressProvider;

import blobawv.ae2retrofit.container.ExtendedMolecularAssemblerContainer;
import blobawv.ae2retrofit.util.IMutableSlot;

public class GuiExtendedMolecularAssembler extends UpgradeableScreen<ExtendedMolecularAssemblerContainer> {

    private final ProgressBar[] bars = new ProgressBar[8];

    public GuiExtendedMolecularAssembler(ExtendedMolecularAssemblerContainer container, PlayerInventory playerInventory, ITextComponent title, ScreenStyle style) {
        super(container, playerInventory, title, style);

        for (int i = 0; i < 8; i++) {
            final int idx = i;
            IProgressProvider provider = new IProgressProvider() {
                @Override public int getCurrentProgress() { return container.getProgress(idx); }
                @Override public int getMaxProgress() { return 100; }
            };
            bars[i] = new ProgressBar(provider, style.getImage("progressBar"), ProgressBar.Direction.VERTICAL);
            this.widgets.add("pb" + i, bars[i]);
        }
    }

    @Override
    protected void init() {
        super.init();

        List<Slot> patterns = this.container.getSlots(SlotSemantic.ENCODED_PATTERN);
        for (int i = 0; i < patterns.size() && i < 8; i++) {
            if (patterns.get(i) instanceof IMutableSlot) {
                ((IMutableSlot) patterns.get(i)).ae2retrofit$setSlotPosition(16 + i * 18, 20);
            }
        }

        List<Slot> outputs = this.container.getSlots(SlotSemantic.MACHINE_OUTPUT);
        for (int i = 0; i < outputs.size() && i < 8; i++) {
            if (outputs.get(i) instanceof IMutableSlot) {
                ((IMutableSlot) outputs.get(i)).ae2retrofit$setSlotPosition(16 + i * 18, 60);
            }
        }
    }

    @Override
    protected void updateBeforeRender() {
        super.updateBeforeRender();
        for (int i = 0; i < 8; i++) {
            bars[i].setFullMsg(new StringTextComponent(this.container.getProgress(i) + "%"));
        }
    }
}