package blobawv.ae2retrofit.client.widget;

import com.mojang.blaze3d.matrix.MatrixStack;

import net.minecraft.client.gui.widget.button.Button;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.StringTextComponent;

import appeng.client.gui.Icon;
import appeng.client.gui.style.Blitter;
import appeng.client.gui.widgets.ITooltip;

import java.util.Collections;
import java.util.List;

public class RequesterToggleButton extends Button implements ITooltip {
    private final Blitter icon;
    private final Blitter iconDisabled;
    private final ITextComponent displayName;
    private final ITextComponent displayHint;
    private boolean isActive;

    public RequesterToggleButton(Blitter on, Blitter off, ITextComponent displayName, ITextComponent displayHint, IPressable onPress) {
        super(0, 0, 16, 16, StringTextComponent.EMPTY, onPress);
        this.icon = on;
        this.iconDisabled = off;
        this.displayName = displayName;
        this.displayHint = displayHint;
    }

    public void setState(final boolean isOn) {
        this.isActive = isOn;
    }

    @Override
    public void renderWidget(MatrixStack matrixStack, final int mouseX, final int mouseY, final float partial) {
        if (this.visible) {
            Icon.TOOLBAR_BUTTON_BACKGROUND.getBlitter().dest(x, y).blit(matrixStack, getBlitOffset());
            (this.isActive ? this.icon : this.iconDisabled).dest(x, y).blit(matrixStack, getBlitOffset());
        }
    }

    @Override
    public List<ITextComponent> getTooltipMessage() {
        return Collections.singletonList(this.isActive ? this.displayName : this.displayHint);
    }

    @Override public int getTooltipAreaX() { return this.x; }
    @Override public int getTooltipAreaY() { return this.y; }
    @Override public int getTooltipAreaWidth() { return 16; }
    @Override public int getTooltipAreaHeight() { return 16; }
    @Override public boolean isTooltipAreaVisible() { return this.visible; }
}