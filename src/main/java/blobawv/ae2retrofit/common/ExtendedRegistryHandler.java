package blobawv.ae2retrofit.common;

import appeng.block.AEBaseBlock;
import appeng.core.Api;
import blobawv.ae2retrofit.AE2Retrofit;
import blobawv.ae2retrofit.block.*;
import blobawv.ae2retrofit.container.*;
import blobawv.ae2retrofit.part.ExtendedInterfacePart;
import blobawv.ae2retrofit.tile.*;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.inventory.container.ContainerType;
import net.minecraft.item.Item;
import net.minecraft.tileentity.TileEntityType;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;

import appeng.api.config.Upgrades;
import appeng.block.AEBaseBlockItem;
import appeng.core.features.ActivityState;
import appeng.core.features.BlockStackSrc;
import appeng.tile.AEBaseTileEntity;
import appeng.tile.misc.InterfaceTileEntity;
import appeng.parts.misc.InterfacePart;

import blobawv.ae2retrofit.ModCompat;
import blobawv.ae2retrofit.item.ItemExtendedInterfacePart;
import blobawv.ae2retrofit.item.ItemExtendedInterfaceUpgrade;

public class ExtendedRegistryHandler {

    public static ExtendedInterfaceBlock BLOCK;
    public static Item ITEM;
    public static TileEntityType<ExtendedInterfaceTileEntity> TILE_TYPE;

    public static Item UPGRADE_ITEM;

    public static ItemExtendedInterfacePart PART_ITEM;
    public static MegaCoProcessorBlock MEGA_BLOCK;
    public static Item MEGA_ITEM;
    public static TileEntityType<MegaCoProcessorTileEntity> MEGA_TILE_TYPE;

    public static ExtendedDriveBlock EXTENDED_DRIVE_BLOCK;
    public static Item EXTENDED_DRIVE_ITEM;
    public static TileEntityType<ExtendedDriveTileEntity> EXTENDED_DRIVE_TILE_TYPE;

    public static Item DRIVE_UPGRADE_ITEM;

    public static ExtendedMolecularAssemblerBlock EXTENDED_MOLECULAR_ASSEMBLER_BLOCK;
    public static Item EXTENDED_MOLECULAR_ASSEMBLER_ITEM;
    public static TileEntityType<ExtendedMolecularAssemblerTileEntity> EXTENDED_MOLECULAR_ASSEMBLER_TILE_TYPE;

    public static RequesterBlock REQUESTER_BLOCK;
    public static Item REQUESTER_ITEM;
    public static TileEntityType<RequesterTileEntity> REQUESTER_TILE_TYPE;

    @SubscribeEvent
    public void onRegisterBlocks(RegistryEvent.Register<Block> event) {
        BLOCK = new ExtendedInterfaceBlock();
        BLOCK.setRegistryName("ae2retrofit", "extended_interface");
        event.getRegistry().register(BLOCK);

        MEGA_BLOCK = new MegaCoProcessorBlock(AEBaseBlock.defaultProps(Material.IRON));
        MEGA_BLOCK.setRegistryName("ae2retrofit", "mega_co_processor");
        event.getRegistry().register(MEGA_BLOCK);

        EXTENDED_DRIVE_BLOCK = new ExtendedDriveBlock();
        EXTENDED_DRIVE_BLOCK.setRegistryName("ae2retrofit", "extended_drive");
        event.getRegistry().register(EXTENDED_DRIVE_BLOCK);

        EXTENDED_MOLECULAR_ASSEMBLER_BLOCK = new ExtendedMolecularAssemblerBlock(AEBaseBlock.defaultProps(Material.IRON));
        EXTENDED_MOLECULAR_ASSEMBLER_BLOCK.setRegistryName("ae2retrofit", "extended_molecular_assembler");
        event.getRegistry().register(EXTENDED_MOLECULAR_ASSEMBLER_BLOCK);

        REQUESTER_BLOCK = new RequesterBlock();
        REQUESTER_BLOCK.setRegistryName("ae2retrofit", "requester");
        event.getRegistry().register(REQUESTER_BLOCK);

        if (ModCompat.FLUIDCRAFT_PRESENT) {
            ExtendedDualRegistryHandler.onRegisterBlocks(event);
        }
    }

    @SubscribeEvent
    public void onRegisterItems(RegistryEvent.Register<Item> event) {
        ITEM = new AEBaseBlockItem(BLOCK, new Item.Properties().group(AE2Retrofit.ITEM_GROUP));
        ITEM.setRegistryName("ae2retrofit", "extended_interface");
        event.getRegistry().register(ITEM);

        PART_ITEM = new ItemExtendedInterfacePart(new Item.Properties().group(AE2Retrofit.ITEM_GROUP));
        PART_ITEM.setRegistryName("ae2retrofit", "extended_interface_part");
        event.getRegistry().register(PART_ITEM);

        MEGA_ITEM = new AEBaseBlockItem(MEGA_BLOCK, new Item.Properties().group(AE2Retrofit.ITEM_GROUP));
        MEGA_ITEM.setRegistryName("ae2retrofit", "mega_co_processor");
        event.getRegistry().register(MEGA_ITEM);

        EXTENDED_DRIVE_ITEM = new AEBaseBlockItem(EXTENDED_DRIVE_BLOCK, new Item.Properties().group(AE2Retrofit.ITEM_GROUP));
        EXTENDED_DRIVE_ITEM.setRegistryName("ae2retrofit", "extended_drive");
        event.getRegistry().register(EXTENDED_DRIVE_ITEM);

        EXTENDED_MOLECULAR_ASSEMBLER_ITEM = new AEBaseBlockItem(EXTENDED_MOLECULAR_ASSEMBLER_BLOCK, new Item.Properties().group(AE2Retrofit.ITEM_GROUP));
        EXTENDED_MOLECULAR_ASSEMBLER_ITEM.setRegistryName("ae2retrofit", "extended_molecular_assembler");
        event.getRegistry().register(EXTENDED_MOLECULAR_ASSEMBLER_ITEM);

        REQUESTER_ITEM = new AEBaseBlockItem(REQUESTER_BLOCK, new Item.Properties().group(AE2Retrofit.ITEM_GROUP));
        REQUESTER_ITEM.setRegistryName("ae2retrofit", "requester");
        event.getRegistry().register(REQUESTER_ITEM);

        if (ModCompat.FLUIDCRAFT_PRESENT) {
            ExtendedDualRegistryHandler.onRegisterItems(event);
        }

        UPGRADE_ITEM = new ItemExtendedInterfaceUpgrade(new Item.Properties().group(AE2Retrofit.ITEM_GROUP))
                .addReplacement(InterfaceTileEntity.class, BLOCK)
                .addPartReplacement(InterfacePart.class, PART_ITEM);
        if (ModCompat.FLUIDCRAFT_PRESENT) {
            ExtendedDualRegistryHandler.addUpgradeTargets((ItemExtendedInterfaceUpgrade) UPGRADE_ITEM);
        }
        UPGRADE_ITEM.setRegistryName("ae2retrofit", "extended_interface_upgrade");
        event.getRegistry().register(UPGRADE_ITEM);

        DRIVE_UPGRADE_ITEM = new ItemExtendedInterfaceUpgrade(new Item.Properties().group(AE2Retrofit.ITEM_GROUP))
                .addReplacement(appeng.tile.storage.DriveTileEntity.class, EXTENDED_DRIVE_BLOCK);
        DRIVE_UPGRADE_ITEM.setRegistryName("ae2retrofit", "extended_drive_upgrade");
        event.getRegistry().register(DRIVE_UPGRADE_ITEM);

        Api.instance().registries().partModels().registerModels(ExtendedInterfacePart.MODELS);
    }

    @SubscribeEvent
    public void onRegisterTileEntities(RegistryEvent.Register<TileEntityType<?>> event) {
        TILE_TYPE = TileEntityType.Builder
                .create(() -> new ExtendedInterfaceTileEntity(ExtendedInterfaceTileEntity.TYPE), BLOCK)
                .build(null);
        TILE_TYPE.setRegistryName("ae2retrofit", "extended_interface");
        event.getRegistry().register(TILE_TYPE);
        ExtendedInterfaceTileEntity.TYPE = TILE_TYPE;
        BLOCK.setTileEntity(ExtendedInterfaceTileEntity.class, () -> new ExtendedInterfaceTileEntity(TILE_TYPE));

        MEGA_TILE_TYPE = TileEntityType.Builder
                .create(() -> new MegaCoProcessorTileEntity(MegaCoProcessorTileEntity.TYPE), MEGA_BLOCK)
                .build(null);
        MEGA_TILE_TYPE.setRegistryName("ae2retrofit", "mega_co_processor");
        event.getRegistry().register(MEGA_TILE_TYPE);
        MegaCoProcessorTileEntity.TYPE = MEGA_TILE_TYPE;
        MEGA_BLOCK.setTileEntity(MegaCoProcessorTileEntity.class,
                () -> new MegaCoProcessorTileEntity(MEGA_TILE_TYPE));

        EXTENDED_DRIVE_TILE_TYPE = TileEntityType.Builder
                .create(() -> new ExtendedDriveTileEntity(ExtendedDriveTileEntity.TYPE), EXTENDED_DRIVE_BLOCK)
                .build(null);
        EXTENDED_DRIVE_TILE_TYPE.setRegistryName("ae2retrofit", "extended_drive");
        event.getRegistry().register(EXTENDED_DRIVE_TILE_TYPE);
        ExtendedDriveTileEntity.TYPE = EXTENDED_DRIVE_TILE_TYPE;
        EXTENDED_DRIVE_BLOCK.setTileEntity(ExtendedDriveTileEntity.class,
                () -> new ExtendedDriveTileEntity(EXTENDED_DRIVE_TILE_TYPE));

        EXTENDED_MOLECULAR_ASSEMBLER_TILE_TYPE = TileEntityType.Builder
                .create(() -> new ExtendedMolecularAssemblerTileEntity(ExtendedMolecularAssemblerTileEntity.TYPE), EXTENDED_MOLECULAR_ASSEMBLER_BLOCK)
                .build(null);
        EXTENDED_MOLECULAR_ASSEMBLER_TILE_TYPE.setRegistryName("ae2retrofit", "extended_molecular_assembler");
        event.getRegistry().register(EXTENDED_MOLECULAR_ASSEMBLER_TILE_TYPE);
        ExtendedMolecularAssemblerTileEntity.TYPE = EXTENDED_MOLECULAR_ASSEMBLER_TILE_TYPE;
        EXTENDED_MOLECULAR_ASSEMBLER_BLOCK.setTileEntity(ExtendedMolecularAssemblerTileEntity.class,
                () -> new ExtendedMolecularAssemblerTileEntity(EXTENDED_MOLECULAR_ASSEMBLER_TILE_TYPE));

        REQUESTER_TILE_TYPE = TileEntityType.Builder
                .create(() -> new RequesterTileEntity(RequesterTileEntity.TYPE), REQUESTER_BLOCK)
                .build(null);
        REQUESTER_TILE_TYPE.setRegistryName("ae2retrofit", "requester");
        event.getRegistry().register(REQUESTER_TILE_TYPE);
        RequesterTileEntity.TYPE = REQUESTER_TILE_TYPE;
        REQUESTER_BLOCK.setTileEntity(RequesterTileEntity.class,
                () -> new RequesterTileEntity(REQUESTER_TILE_TYPE));

        if (ModCompat.FLUIDCRAFT_PRESENT) {
            ExtendedDualRegistryHandler.onRegisterTileEntities(event);
        }
    }

    @SubscribeEvent
    public void onRegisterContainers(RegistryEvent.Register<ContainerType<?>> event) {
        event.getRegistry().register(ExtendedInterfaceContainer.TYPE);

        event.getRegistry().register(RenameInterfaceContainer.TYPE);

        event.getRegistry().register(ExtendedDriveContainer.TYPE);

        event.getRegistry().register(ExtendedMolecularAssemblerContainer.TYPE);

        event.getRegistry().register(RequesterContainer.TYPE);

        if (ModCompat.FLUIDCRAFT_PRESENT) {
            ExtendedDualRegistryHandler.onRegisterContainers(event);
        }
    }

    @SubscribeEvent
    public void onCommonSetup(FMLCommonSetupEvent event) {
        AEBaseTileEntity.registerTileItem(ExtendedInterfaceTileEntity.class,
                new BlockStackSrc(BLOCK, ActivityState.Enabled));
        Upgrades.CRAFTING.registerItem(BLOCK, 1);
        Upgrades.CRAFTING.registerItem(PART_ITEM, 1);

        AEBaseTileEntity.registerTileItem(ExtendedDriveTileEntity.class,
                new BlockStackSrc(EXTENDED_DRIVE_BLOCK, ActivityState.Enabled));

        Upgrades.SPEED.registerItem(EXTENDED_MOLECULAR_ASSEMBLER_ITEM, 5);

        if (ModCompat.FLUIDCRAFT_PRESENT) {
            ExtendedDualRegistryHandler.onCommonSetup();
        }
    }
}