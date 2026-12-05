package blobawv.ae2retrofit.client;

import com.mojang.blaze3d.matrix.MatrixStack;

import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.util.text.ITextComponent;

import org.lwjgl.glfw.GLFW;

import appeng.client.gui.AEBaseScreen;
import appeng.client.gui.style.ScreenStyle;
import appeng.client.gui.widgets.AETextField;

import blobawv.ae2retrofit.container.RenameInterfaceContainer;

public class RenameInterfaceScreen extends AEBaseScreen<RenameInterfaceContainer> {

    private AETextField textField;

    public RenameInterfaceScreen(RenameInterfaceContainer container, PlayerInventory inv, ITextComponent title,
                                 ScreenStyle style) {
        super(container, inv, title, style);
    }

    @Override
    public void init() {
        super.init();
        this.textField = new AETextField(this.font, this.guiLeft + 8, this.guiTop + 24, 160, 12);
        this.textField.setMaxStringLength(32);
        this.textField.setText(this.container.currentName);
        this.textField.setVisible(true);
        this.textField.setResponder(this::onTextChanged);
        this.addListener(this.textField);
        this.setListenerDefault(this.textField);
        this.changeFocus(true);
        this.textField.setEnableBackgroundDrawing(false);
        this.textField.setTextColor(0xFFFFFF);
    }

    private void onTextChanged(String text) {
        this.container.setNameFromClient(text);
    }

    @Override
    public void drawBG(MatrixStack ms, int offsetX, int offsetY, int mouseX, int mouseY, float partialTicks) {
        super.drawBG(ms, offsetX, offsetY, mouseX, mouseY, partialTicks);
        if (this.textField != null) {
            this.textField.render(ms, mouseX, mouseY, partialTicks);
        }
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (this.textField != null && this.textField.isFocused()) {
            if (keyCode == GLFW.GLFW_KEY_ENTER) {
                this.textField.setFocused2(false);
                this.closeScreen();
                return true;
            }
            if (this.textField.keyPressed(keyCode, scanCode, modifiers)) {
                return true;
            }
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }
}