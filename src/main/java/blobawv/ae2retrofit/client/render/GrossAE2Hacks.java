package blobawv.ae2retrofit.client.render;

import java.lang.reflect.Constructor;

import net.minecraft.client.renderer.model.IBakedModel;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;

public final class GrossAE2Hacks {

    private static final Constructor<?> LIGHT_BAKED_MODEL_CTOR;

    static {
        try {
            final Class<?> clazz = Class.forName("appeng.client.render.crafting.LightBakedModel");
            LIGHT_BAKED_MODEL_CTOR = clazz.getDeclaredConstructor(
                    TextureAtlasSprite.class,
                    TextureAtlasSprite.class,
                    TextureAtlasSprite.class,
                    TextureAtlasSprite.class,
                    TextureAtlasSprite.class);
            LIGHT_BAKED_MODEL_CTOR.setAccessible(true);
        } catch (ReflectiveOperationException e) {
            throw new ExceptionInInitializerError(e);
        }
    }

    private GrossAE2Hacks() {}

    public static IBakedModel createLightBakedModel(TextureAtlasSprite ringCorner,
                                                    TextureAtlasSprite ringHor, TextureAtlasSprite ringVer,
                                                    TextureAtlasSprite base, TextureAtlasSprite light) {
        try {
            return (IBakedModel) LIGHT_BAKED_MODEL_CTOR.newInstance(ringCorner, ringHor, ringVer, base, light);
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException("ae2retrofit: failed to create LightBakedModel", e);
        }
    }
}