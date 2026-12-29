package client.lite;

import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.client.renderer.entity.RenderEntityItem;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.client.resources.model.IBakedModel;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;

public class FlatItems extends Render<EntityItem> {
    private RenderEntityItem vanilla;

    public FlatItems(RenderManager manager) {
        super(manager);
    }

    @Override
    public void doRender(EntityItem entity, double x, double y, double z, float yaw, float partialTicks) {
        if (!Extras.Toggle.PHYSICS.on) {
            if (vanilla == null) vanilla = new RenderEntityItem(renderManager, LiteClient.mc.getRenderItem());
            vanilla.doRender(entity, x, y, z, yaw, partialTicks);
            return;
        }
        ItemStack stack = entity.getEntityItem();
        if (stack == null || stack.getItem() == null) return;
        IBakedModel model = LiteClient.mc.getRenderItem().getItemModelMesher().getItemModel(stack);
        bindTexture(TextureMap.locationBlocksTexture);
        GlStateManager.pushMatrix();
        GlStateManager.enableRescaleNormal();
        GlStateManager.color(1F, 1F, 1F, 1F);
        GlStateManager.translate(x, y + (model.isGui3d() ? 0.13 : 0.02), z);
        GlStateManager.rotate(entity.getEntityId() * 47 % 360, 0F, 1F, 0F);
        if (!entity.onGround) GlStateManager.rotate((entity.ticksExisted + partialTicks) * 25F, 1F, 0F, 0F);
        else if (!model.isGui3d()) GlStateManager.rotate(90F, 1F, 0F, 0F);
        float size = (model.isGui3d() ? 0.25F : 0.5F) * new float[] {0.7F, 1F, 1.5F}[Setting.ITEM_SIZE.get()];
        GlStateManager.scale(size, size, size);
        LiteClient.mc.getRenderItem().renderItem(stack, model);
        GlStateManager.disableRescaleNormal();
        GlStateManager.popMatrix();
    }

    @Override
    protected ResourceLocation getEntityTexture(EntityItem entity) {
        return TextureMap.locationBlocksTexture;
    }
}
