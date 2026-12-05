package blobawv.ae2retrofit.client;

import java.util.Arrays;
import java.util.List;

import appeng.container.SlotSemantic;
import blobawv.ae2retrofit.client.widget.RequesterToggleButton;
import blobawv.ae2retrofit.util.IMutableSlot;
import com.mojang.blaze3d.matrix.MatrixStack;

import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.container.Slot;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.StringTextComponent;
import net.minecraft.util.text.TextFormatting;

import appeng.client.gui.AEBaseScreen;
import appeng.client.gui.style.Blitter;
import appeng.client.gui.style.ScreenStyle;
import appeng.client.gui.widgets.AETextField;

import blobawv.ae2retrofit.container.RequesterContainer;
import net.minecraft.util.text.TranslationTextComponent;

public class RequesterScreen extends AEBaseScreen<RequesterContainer> {

    private final AETextField[] targets = new AETextField[4];
    private final AETextField[] batches = new AETextField[4];
    private final RequesterToggleButton[] toggles = new RequesterToggleButton[4];

    private final Blitter STATUS_LIGHT = Blitter.texture("guis/requester_states.png", 16, 64);
    private static final Blitter ICON_ON = Blitter.texture("guis/requester_icons.png", 16, 32).src(0, 0, 16, 16);
    private static final Blitter ICON_OFF = Blitter.texture("guis/requester_icons.png", 16, 32).src(0, 16, 16, 16);

    public RequesterScreen(RequesterContainer container, PlayerInventory inv, ITextComponent title, ScreenStyle style) {
        super(container, inv, title, style);
    }

    @Override
    public void init() {
        super.init();

        List<Slot> configSlots = this.container.getSlots(SlotSemantic.CONFIG);
        for (int i = 0; i < configSlots.size() && i < 4; i++) {
            if (configSlots.get(i) instanceof IMutableSlot) {
                ((IMutableSlot) configSlots.get(i)).ae2retrofit$setSlotPosition(10, 19 + i * 24);
            }
        }

        for (int i = 0; i < 4; i++) {
            final int idx = i;
            int y = 20 + i * 24;

            targets[i] = new AETextField(this.font, this.guiLeft + 30, this.guiTop + y, 40, 14);
            targets[i].setEnableBackgroundDrawing(false);
            targets[i].setText(String.valueOf(container.getTarget(i)));
            targets[i].setResponder(text -> container.updateTarget(idx, parseAmount(text, container.getTarget(idx))));
            this.addListener(targets[i]);

            batches[i] = new AETextField(this.font, this.guiLeft + 75, this.guiTop + y, 40, 14);
            batches[i].setEnableBackgroundDrawing(false);
            batches[i].setText(String.valueOf(container.getBatch(i)));
            batches[i].setResponder(text -> container.updateBatch(idx, parseAmount(text, container.getBatch(idx))));
            this.addListener(batches[i]);

            toggles[i] = new RequesterToggleButton(
                    ICON_ON,
                    ICON_OFF,
                    new TranslationTextComponent("gui.ae2retrofit.requester.on"),
                    new TranslationTextComponent("gui.ae2retrofit.requester.off"),
                    btn -> container.updateEnabled(idx, !container.getEnabled(idx))
            );

            toggles[i].x = this.guiLeft + 120;
            toggles[i].y = this.guiTop + y-1;
            this.addButton(toggles[i]);
        }
    }

    private long parseAmount(String text, long defaultVal) {
        if (text == null || text.isEmpty()) return defaultVal;
        text = text.trim().toLowerCase();
        long mult = 1;
        if (text.endsWith("k")) { mult = 1000; text = text.substring(0, text.length() - 1); }
        else if (text.endsWith("m")) { mult = 1000000; text = text.substring(0, text.length() - 1); }
        else if (text.endsWith("g")) { mult = 1000000000; text = text.substring(0, text.length() - 1); }

        try {
            long val = Long.parseLong(text.trim());
            long res = val * mult;
            if (res < 0) return 0;
            return Math.min(res, 2147483647); // Max 32-bit integer
        } catch (NumberFormatException e) {
            return defaultVal;
        }
    }

    @Override
    protected void updateBeforeRender() {
        super.updateBeforeRender();
        for (int i = 0; i < 4; i++) {
            if (!targets[i].isFocused()) targets[i].setText(String.valueOf(container.getTarget(i)));
            if (!batches[i].isFocused()) batches[i].setText(String.valueOf(container.getBatch(i)));
            toggles[i].setState(container.getEnabled(i));
        }
    }

    @Override
    public void drawBG(MatrixStack ms, int offsetX, int offsetY, int mouseX, int mouseY, float partialTicks) {
        super.drawBG(ms, offsetX, offsetY, mouseX, mouseY, partialTicks);

        for (int i = 0; i < 4; i++) {
            targets[i].render(ms, mouseX, mouseY, partialTicks);
            batches[i].render(ms, mouseX, mouseY, partialTicks);

            int status = container.getStatus(i);
            STATUS_LIGHT.src(0, status * 16, 16, 16)
                    .dest(this.guiLeft + 140, this.guiTop + 19 + i * 24)
                    .blit(ms, this.getBlitOffset());
        }
    }

    @Override
    public void render(MatrixStack matrixStack, int mouseX, int mouseY, float partialTicks) {
        super.render(matrixStack, mouseX, mouseY, partialTicks);

        int mx = mouseX - this.guiLeft;
        int my = mouseY - this.guiTop;

        for (int i = 0; i < 4; i++) {
            if (targets[i].isMouseOver(mouseX, mouseY)) {
                drawTooltip(matrixStack, mouseX, mouseY, Arrays.asList(
                        new TranslationTextComponent("gui.ae2retrofit.target"),
                        new TranslationTextComponent("gui.ae2retrofit.target.desc").mergeStyle(TextFormatting.GRAY)
                ));
                break;
            } else if (batches[i].isMouseOver(mouseX, mouseY)) {
                drawTooltip(matrixStack, mouseX, mouseY, Arrays.asList(
                        new TranslationTextComponent("gui.ae2retrofit.batch"),
                        new TranslationTextComponent("gui.ae2retrofit.batch.desc").mergeStyle(TextFormatting.GRAY)
                ));
                break;
            } else {
                int bx = 140;
                int by = 20 + i * 24;
                if (mx >= bx && mx <= bx + 16 && my >= by && my <= by + 16) {
                    int status = container.getStatus(i);
                    List<ITextComponent> tooltip;
                    switch (status) {
                        case 0:
                            tooltip = Arrays.asList(new TranslationTextComponent("gui.ae2retrofit.status.off"), new TranslationTextComponent("gui.ae2retrofit.status.off.desc").mergeStyle(TextFormatting.GRAY));
                            break;
                        case 1:
                            tooltip = Arrays.asList(new TranslationTextComponent("gui.ae2retrofit.status.stuck"), new TranslationTextComponent("gui.ae2retrofit.status.stuck.desc").mergeStyle(TextFormatting.RED));
                            break;
                        case 2:
                            tooltip = Arrays.asList(new TranslationTextComponent("gui.ae2retrofit.status.processing"), new TranslationTextComponent("gui.ae2retrofit.status.processing.desc").mergeStyle(TextFormatting.YELLOW));
                            break;
                        case 3:
                            tooltip = Arrays.asList(new TranslationTextComponent("gui.ae2retrofit.status.done"), new TranslationTextComponent("gui.ae2retrofit.status.done.desc").mergeStyle(TextFormatting.GREEN));
                            break;
                        default: tooltip = Arrays.asList(new StringTextComponent("Unknown"));
                    }
                    drawTooltip(matrixStack, mouseX, mouseY, tooltip);
                    break;
                }
            }
        }
    }
}