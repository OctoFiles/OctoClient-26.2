package dev.octoclient.module.hud;

import com.mojang.math.Axis;
import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.NumberSetting;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import org.joml.Vector3f;

public class Skin3DHud extends HudModule {
   private final NumberSetting detailDistance = new NumberSetting("Detail Distance", "Distance before skin overlays are simplified", 64.0, 0.0, 256.0, 1.0);
   private final BooleanSetting showHat = new BooleanSetting("Show Hat", "Show the outer head layer", true);
   private final BooleanSetting snowJacket = new BooleanSetting("Snow Jacket", "Show the jacket overlay", true);
   private final BooleanSetting leftSleeve = new BooleanSetting("Show Left Sleeve", "Show the left sleeve overlay", true);
   private final BooleanSetting rightSleeve = new BooleanSetting("Show Right Sleeve", "Show the right sleeve overlay", true);
   private final BooleanSetting leftPants = new BooleanSetting("Show Left Pants", "Show the left pants overlay", true);
   private final BooleanSetting rightPants = new BooleanSetting("Show Right Pants", "Show the right pants overlay", true);
   private final NumberSetting voxelSize = new NumberSetting("Voxel Size", "Overall skin model voxel scale", 1.0, 0.5, 2.0, 0.05);

   public Skin3DHud() {
      super("3D Skin", "Show your player skin as a 3D HUD model", '3');
      this.addSetting(this.detailDistance);
      this.addSetting(this.showHat);
      this.addSetting(this.snowJacket);
      this.addSetting(this.leftSleeve);
      this.addSetting(this.rightSleeve);
      this.addSetting(this.leftPants);
      this.addSetting(this.rightPants);
      this.addSetting(this.voxelSize);
      this.x = 20.0F;
      this.y = 90.0F;
   }

   @Override
   public void render(HudDrawContext ctx, float tickDelta) {
      if (ctx.mc.player == null) {
         this.width = 64.0F;
         this.height = 120.0F;
      } else {
         double cameraDistance = ctx.mc.gameRenderer.mainCamera().position().distanceTo(ctx.player().position());
         boolean showDetail = cameraDistance <= (double)this.detailDistance.getFloat();
         EntityRenderState state = ctx.mc.getEntityRenderDispatcher().getRenderer(ctx.mc.player).createRenderState(ctx.mc.player, tickDelta);
         if (state instanceof AvatarRenderState avatar) {
            avatar.showHat = showDetail && this.showHat.isEnabled();
            avatar.showJacket = showDetail && this.snowJacket.isEnabled();
            avatar.showLeftSleeve = showDetail && this.leftSleeve.isEnabled();
            avatar.showRightSleeve = showDetail && this.rightSleeve.isEnabled();
            avatar.showLeftPants = showDetail && this.leftPants.isEnabled();
            avatar.showRightPants = showDetail && this.rightPants.isEnabled();
            avatar.scale = avatar.scale * this.voxelSize.getFloat();
            if (avatar.scale != 0.0F) {
               avatar.boundingBoxWidth = avatar.boundingBoxWidth / avatar.scale;
               avatar.boundingBoxHeight = avatar.boundingBoxHeight / avatar.scale;
            }
         }

         if (state instanceof LivingEntityRenderState living) {
            living.bodyRot = 180.0F;
            living.yRot = 180.0F;
            living.xRot = 0.0F;
         }

         state.nameTag = null;
         state.shadowPieces.clear();
         state.outlineColor = 0;
         int widgetWidth = 64;
         int widgetHeight = 120;
         float bob = state.boundingBoxHeight / 2.0F + 0.0625F;
         ctx.gfx
            .entity(
               state,
               64.0F,
               new Vector3f(0.0F, bob, 0.0F),
               Axis.YP.rotationDegrees(180.0F),
               Axis.XP.rotationDegrees(0.0F),
               (int)this.x,
               (int)this.y,
               (int)this.x + widgetWidth,
               (int)this.y + widgetHeight
            );
         this.width = (float)widgetWidth;
         this.height = (float)widgetHeight;
      }
   }
}
