package blobawv.ae2retrofit.client;

import blobawv.ae2retrofit.client.render.ExDriveModel;
import blobawv.ae2retrofit.client.render.ExtendedDriveLedTileEntityRenderer;
import blobawv.ae2retrofit.client.render.ExtendedMolecularAssemblerRenderer;
import blobawv.ae2retrofit.common.ExtendedRegistryHandler;
import blobawv.ae2retrofit.tile.ExtendedDriveTileEntity;
import blobawv.ae2retrofit.tile.ExtendedMolecularAssemblerTileEntity;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.RenderTypeLookup;
import net.minecraft.client.renderer.texture.AtlasTexture;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.client.event.ModelRegistryEvent;
import net.minecraftforge.client.model.ModelLoader;
import net.minecraftforge.client.model.ModelLoaderRegistry;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.client.event.TextureStitchEvent;

import blobawv.ae2retrofit.AE2Retrofit;

@OnlyIn(Dist.CLIENT)
@Mod.EventBusSubscriber(modid = AE2Retrofit.MODID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class RetrofitClientSetup {

    private RetrofitClientSetup() {}

    @SubscribeEvent
    public static void onTextureStitchPre(TextureStitchEvent.Pre event) {
        if (!event.getMap().getTextureLocation().equals(AtlasTexture.LOCATION_BLOCKS_TEXTURE)) {
            return;
        }
        event.addSprite(new ResourceLocation(AE2Retrofit.MODID, "blocks/mega_co_processor_base"));
        event.addSprite(new ResourceLocation(AE2Retrofit.MODID, "blocks/mega_co_processor_light"));
    }

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            RenderTypeLookup.setRenderLayer(ExtendedRegistryHandler.MEGA_BLOCK, RenderType.getCutout());
            RenderTypeLookup.setRenderLayer(ExtendedRegistryHandler.EXTENDED_DRIVE_BLOCK, RenderType.getCutout());
            RenderTypeLookup.setRenderLayer(ExtendedRegistryHandler.EXTENDED_MOLECULAR_ASSEMBLER_BLOCK, RenderType.getCutout());
        });
        ClientRegistry.bindTileEntityRenderer(ExtendedDriveTileEntity.TYPE,
                ExtendedDriveLedTileEntityRenderer::new);
        ClientRegistry.bindTileEntityRenderer(ExtendedMolecularAssemblerTileEntity.TYPE, ExtendedMolecularAssemblerRenderer::new);
    }

    @SubscribeEvent
    public static void onModelRegistry(ModelRegistryEvent event) {
        ModelLoaderRegistry.registerLoader(new ResourceLocation("ae2retrofit", "extended_drive"),
                new ExDriveModel.Loader());

        ModelLoader.addSpecialModel(blobawv.ae2retrofit.client.render.ExtendedMolecularAssemblerRenderer.LIGHTS_MODEL);
    }
}