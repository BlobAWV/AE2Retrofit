package blobawv.ae2retrofit.container;

import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.container.ContainerType;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.StringTextComponent;

import appeng.api.config.SecurityPermissions;
import appeng.container.AEBaseContainer;
import appeng.container.implementations.ContainerTypeBuilder;
import appeng.helpers.ICustomNameObject;
import appeng.helpers.IInterfaceHost;
import appeng.parts.AEBasePart;

public class RenameInterfaceContainer extends AEBaseContainer {

    public static final ContainerType<RenameInterfaceContainer> TYPE = ContainerTypeBuilder
            .create((id, inv, host) -> new RenameInterfaceContainer(id, inv, host), IInterfaceHost.class)
            .requirePermission(SecurityPermissions.BUILD)
            .withInitialData(
                    (host, buf) -> buf.writeString(readName(host)),
                    (host, container, buf) -> container.currentName = buf.readString(32))
            .build("rename_interface");

    public String currentName = "";

    private final IInterfaceHost host;

    public RenameInterfaceContainer(int id, PlayerInventory ip, IInterfaceHost te) {
        super(TYPE, id, ip, te);
        this.host = te;
        if (isServer()) {
            this.currentName = readName(te);
        }
        registerClientAction("setName", String.class, this::applyName);
        createPlayerInventorySlots(ip);
    }

    public void setNameFromClient(String name) {
        if (isClient()) {
            sendClientAction("setName", name == null ? "" : name);
        }
    }

    private void applyName(String name) {
        if (!isServer()) return;
        if (name == null) name = "";
        if (name.length() > 32) name = name.substring(0, 32);
        name = name.replaceAll("[\\x00-\\x1f\\x7f]", "");

        boolean applied = false;
        if (host instanceof TileEntity) {
            applied = setCustomNameOnTE((TileEntity) host, name);
        } else if (host instanceof AEBasePart) {
            setCustomNameOnPart((AEBasePart) host, name);
            applied = true;
        }
        if (applied) {
            host.saveChanges();
            this.currentName = name;
        }
    }

    private static String readName(IInterfaceHost host) {
        if (host instanceof ICustomNameObject) {
            ICustomNameObject cno = (ICustomNameObject) host;
            if (cno.hasCustomInventoryName()) {
                return cno.getCustomInventoryName().getString();
            }
        }
        return "";
    }

    private static boolean setCustomNameOnTE(TileEntity te, String name) {
        final ITextComponent customName = name.isEmpty() ? null : new StringTextComponent(name);
        Class<?> clazz = te.getClass();
        while (clazz != null && clazz != Object.class) {
            try {
                final java.lang.reflect.Method m = clazz.getDeclaredMethod("setCustomName", ITextComponent.class);
                m.setAccessible(true);
                m.invoke(te, customName);
                te.markDirty();
                return true;
            } catch (NoSuchMethodException ignored) {
            } catch (Exception ignored) {
            }
            try {
                final java.lang.reflect.Method m = clazz.getDeclaredMethod("setName", String.class);
                m.setAccessible(true);
                m.invoke(te, name);
                te.markDirty();
                return true;
            } catch (NoSuchMethodException ignored) {
            } catch (Exception ignored) {
            }
            clazz = clazz.getSuperclass();
        }
        return false;
    }

    private static void setCustomNameOnPart(AEBasePart part, String name) {
        final ItemStack is = part.getItemStack();
        if (name.isEmpty()) {
            if (is.hasTag() && is.getTag().contains("display", 10)) {
                final CompoundNBT display = is.getTag().getCompound("display");
                display.remove("Name");
                if (display.isEmpty()) {
                    is.getTag().remove("display");
                }
                if (is.getTag().isEmpty()) {
                    is.setTag(null);
                }
            }
        } else {
            final CompoundNBT tag = is.hasTag() ? is.getTag() : new CompoundNBT();
            final CompoundNBT display = tag.contains("display", 10)
                    ? tag.getCompound("display")
                    : new CompoundNBT();
            display.putString("Name", ITextComponent.Serializer.toJson(new StringTextComponent(name)));
            tag.put("display", display);
            is.setTag(tag);
        }
    }
}