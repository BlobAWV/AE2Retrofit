package blobawv.ae2retrofit.mixins;

import java.util.function.Function;

import net.minecraft.client.renderer.model.IBakedModel;
import net.minecraft.client.renderer.model.IModelTransform;
import net.minecraft.client.renderer.model.ItemOverrideList;
import net.minecraft.client.renderer.model.ModelBakery;
import net.minecraft.client.renderer.model.RenderMaterial;
import net.minecraft.client.renderer.texture.AtlasTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.client.model.IModelConfiguration;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import blobawv.ae2retrofit.client.render.GrossAE2Hacks;

@OnlyIn(Dist.CLIENT)
@Mixin(targets = "appeng.client.render.crafting.CraftingCubeModel")
public abstract class MixinCraftingCubeModel {

    @Shadow(remap = false) private static RenderMaterial RING_CORNER;
    @Shadow(remap = false) private static RenderMaterial RING_SIDE_HOR;
    @Shadow(remap = false) private static RenderMaterial RING_SIDE_VER;

    private static final ResourceLocation MEGA_FORMED_MODEL =
            new ResourceLocation("ae2retrofit", "block/mega_co_processor_formed");
    private static final RenderMaterial MEGA_BASE  = ae2retrofit$texture("mega_co_processor_base");
    private static final RenderMaterial MEGA_LIGHT = ae2retrofit$texture("mega_co_processor_light");
    private static final RenderMaterial MISSINGNO  = new RenderMaterial(
            AtlasTexture.LOCATION_BLOCKS_TEXTURE,
            new ResourceLocation("minecraft", "missingno"));

    @Inject(method = "bake", at = @At("HEAD"), cancellable = true, remap = false)
    private void ae2retrofit$bakeMega(IModelConfiguration owner, ModelBakery bakery,
                                      Function<RenderMaterial, TextureAtlasSprite> spriteGetter, IModelTransform modelTransform,
                                      ItemOverrideList overrides, ResourceLocation modelLocation,
                                      CallbackInfoReturnable<IBakedModel> cir) {

        if (!MEGA_FORMED_MODEL.equals(modelLocation)) {
            return;
        }

        final TextureAtlasSprite base = spriteGetter.apply(MEGA_BASE);
        final TextureAtlasSprite light = spriteGetter.apply(MEGA_LIGHT);
        final TextureAtlasSprite missing = spriteGetter.apply(MISSINGNO);

        if (base == missing || light == missing) {
            return;
        }

        cir.setReturnValue(GrossAE2Hacks.createLightBakedModel(
                spriteGetter.apply(RING_CORNER),
                spriteGetter.apply(RING_SIDE_HOR),
                spriteGetter.apply(RING_SIDE_VER),
                base,
                light
        ));
    }

    @Unique
    private static RenderMaterial ae2retrofit$texture(String name) {
        return new RenderMaterial(
                AtlasTexture.LOCATION_BLOCKS_TEXTURE,
                new ResourceLocation("ae2retrofit", "blocks/" + name));
    }

}