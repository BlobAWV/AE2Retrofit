package blobawv.ae2retrofit.client.render;

import java.util.Collection;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Stream;

import com.google.common.collect.ImmutableSet;
import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonObject;

import net.minecraft.client.renderer.model.IBakedModel;
import net.minecraft.client.renderer.model.IModelTransform;
import net.minecraft.client.renderer.model.ItemOverrideList;
import net.minecraft.client.renderer.model.ModelBakery;
import net.minecraft.client.renderer.model.RenderMaterial;
import net.minecraft.client.renderer.texture.AtlasTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.resources.IResourceManager;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.model.IModelConfiguration;
import net.minecraftforge.client.model.IModelLoader;

import appeng.api.client.ICellModelRegistry;
import appeng.client.render.BasicUnbakedModel;
import appeng.core.Api;

public class ExDriveModel implements BasicUnbakedModel<ExDriveModel> {

    private static final ResourceLocation MODEL_BASE =
            new ResourceLocation("ae2retrofit:block/extended_drive_base");
    private static final ResourceLocation MODEL_CELL_EMPTY =
            new ResourceLocation("appliedenergistics2:block/drive/drive_cell_empty");
    private static final IModelTransform IDENTITY_TRANSFORM = new IModelTransform() {};
    @Override
    public Stream<RenderMaterial> getAdditionalTextures() {
        return Stream.of(
                texture("blocks/drive_inside"),
                texture("blocks/drive_side"),
                texture("blocks/drive_bottom"),
                texture("blocks/drive_top"),
                texture("blocks/drive_front"));
    }

    private static RenderMaterial texture(String path) {
        return new RenderMaterial(AtlasTexture.LOCATION_BLOCKS_TEXTURE,
                new ResourceLocation("ae2retrofit", path));
    }

    @Override
    public IBakedModel bake(IModelConfiguration owner, ModelBakery bakery,
                            Function<RenderMaterial, TextureAtlasSprite> spriteGetter, IModelTransform modelTransform,
                            ItemOverrideList overrides, ResourceLocation modelLocation) {
       ICellModelRegistry cellRegistry = Api.instance().client().cells();
        final Map<Item, IBakedModel> cellModels = new IdentityHashMap<>();
        for (Map.Entry<Item, ResourceLocation> entry : cellRegistry.models().entrySet()) {
            cellModels.put(entry.getKey(), bakery.getBakedModel(entry.getValue(), IDENTITY_TRANSFORM, spriteGetter));
        }
        final IBakedModel baseModel = bakery.getBakedModel(MODEL_BASE, modelTransform, spriteGetter);
        final IBakedModel defaultCell = bakery.getBakedModel(cellRegistry.getDefaultModel(), IDENTITY_TRANSFORM, spriteGetter);
        cellModels.put(Items.AIR, bakery.getBakedModel(MODEL_CELL_EMPTY, IDENTITY_TRANSFORM, spriteGetter));
        return new ExDriveBakedModel(baseModel, cellModels, defaultCell);
    }

    @Override
    public Collection<ResourceLocation> getModelDependencies() {
        final ICellModelRegistry cells = Api.instance().client().cells();
        return ImmutableSet.<ResourceLocation>builder()
                .add(cells.getDefaultModel())
                .addAll(cells.models().values())
                .build();
    }

    public static class Loader implements IModelLoader<ExDriveModel> {
        @Override public ExDriveModel read(JsonDeserializationContext ctx, JsonObject modelContents) { return new ExDriveModel(); }
        @Override public void onResourceManagerReload(IResourceManager rm) {}
    }
}