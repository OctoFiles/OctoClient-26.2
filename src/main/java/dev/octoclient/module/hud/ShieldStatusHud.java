package dev.octoclient.module.hud;

import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.ColorSetting;
import dev.octoclient.module.setting.ModeSetting;
import dev.octoclient.util.Draw;
import java.util.List;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public class ShieldStatusHud extends HudModule {
   private static ShieldStatusHud instance;
   private static final ThreadLocal<ShieldStatusHud.ShieldRenderContext> RENDER_CONTEXT = new ThreadLocal<>();
   private final ColorSetting readyColor = new ColorSetting("Ready Color", "Shield is ready to block", -12397678);
   private final ColorSetting disabledColor = new ColorSetting("Disabled Color", "Shield is on cooldown", -41107);
   private final BooleanSetting interpolation = new BooleanSetting("Interpolation", "Blend colors as the shield recharges", true);
   private final ModeSetting display = new ModeSetting("Display", "Show cooldown as text or a progress bar", "Text", List.of("Text", "Bar"));

   public ShieldStatusHud() {
      super("Shield Status", "Show shield block cooldown status", 'S');
      this.addSetting(this.readyColor);
      this.addSetting(this.disabledColor);
      this.addSetting(this.interpolation);
      this.addSetting(this.display);
      instance = this;
      this.x = 4.0F;
      this.y = 82.0F;
   }

   public static void beginFirstPersonRender(LivingEntity entity, ItemStack stack, ItemDisplayContext context) {
      if (instance != null && instance.isEnabled() && entity instanceof Player player && stack.is(Items.SHIELD) && isFirstPerson(context)) {
         RENDER_CONTEXT.set(new ShieldStatusHud.ShieldRenderContext(player, stack));
         return;
      }

      RENDER_CONTEXT.remove();
   }

   public static void endFirstPersonRender() {
      RENDER_CONTEXT.remove();
   }

   public static int tintShieldBase(int originalColor) {
      ShieldStatusHud.ShieldRenderContext context = RENDER_CONTEXT.get();
      ShieldStatusHud module = instance;
      if (context != null && module != null && module.isEnabled()) {
         float cooldown = context.player().getCooldowns().getCooldownPercent(context.stack(), 0.0F);
         float readiness = 1.0F - cooldown;
         int status = module.interpolation.isEnabled()
            ? blend(module.disabledColor.getValue(), module.readyColor.getValue(), readiness)
            : cooldown > 0.0F ? module.disabledColor.getValue() : module.readyColor.getValue();
         float opacity = (float)(status >>> 24 & 0xFF) / 255.0F;
         int r = tintChannel(originalColor >>> 16 & 0xFF, status >>> 16 & 0xFF, opacity);
         int g = tintChannel(originalColor >>> 8 & 0xFF, status >>> 8 & 0xFF, opacity);
         int b = tintChannel(originalColor & 0xFF, status & 0xFF, opacity);
         return originalColor & 0xFF000000 | r << 16 | g << 8 | b;
      } else {
         return originalColor;
      }
   }

   @Override
   public void render(HudDrawContext ctx, float tickDelta) {
      LocalPlayer player = ctx.player();
      if (player != null) {
         ItemStack shield = player.getMainHandItem().is(Items.SHIELD)
            ? player.getMainHandItem()
            : (player.getOffhandItem().is(Items.SHIELD) ? player.getOffhandItem() : ItemStack.EMPTY);
         if (!shield.isEmpty()) {
            float cooldown = player.getCooldowns().getCooldownPercent(shield, tickDelta);
            float readiness = 1.0F - cooldown;
            int currentColor = this.interpolation.isEnabled()
               ? blend(this.disabledColor.getValue(), this.readyColor.getValue(), readiness)
               : cooldown > 0.0F ? this.disabledColor.getValue() : this.readyColor.getValue();
            String value = cooldown > 0.0F ? Math.round(readiness * 100.0F) + "%" : "Ready";
            if (this.display.getValue().equals("Bar")) {
               float valueW = (float)ctx.textWidth(pxStable(value));
               float labelW = (float)ctx.textWidth("Shield");
               float w = 22.0F + valueW + 3.5F + labelW + 7.0F + 26.0F + 7.0F;
               int panelWidth = (int)Math.ceil(w);
               this.width = w;
               this.height = 20.0F;
               this.pxPanel(ctx, (int)this.x, (int)this.y, panelWidth, 20);
               pxIcon(ctx, "shield", this.x + 12.0F, this.y + 10.0F, 10.0F, this.color());
               pxText(ctx, value, this.x + 22.0F, this.y + 5.5F, currentColor);
               pxTextScaled(ctx, "Shield", this.x + 22.0F + valueW + 3.5F, this.y + 6.8F, PX_LABEL, 0.85F);
               float barX = this.x + 22.0F + valueW + 3.5F + labelW + 7.0F;
               float barY = this.y + 8.25F;
               Draw.shapeF(ctx.gfx, barX, barY, 26.0F, 3.5F, 1.75F, 654311423);
               Draw.shapeF(ctx.gfx, barX, barY, Math.max(3.5F, 26.0F * Math.min(1.0F, Math.max(0.0F, readiness))), 3.5F, 1.75F, currentColor);
            } else {
               this.pxStat(ctx, "shield", value, "Shield", currentColor);
            }
         }
      }
   }

   private static int blend(int from, int to, float amount) {
      float t = Math.max(0.0F, Math.min(1.0F, amount));
      int r = Math.round((float)(from >>> 16 & 0xFF) * (1.0F - t) + (float)(to >>> 16 & 0xFF) * t);
      int g = Math.round((float)(from >>> 8 & 0xFF) * (1.0F - t) + (float)(to >>> 8 & 0xFF) * t);
      int b = Math.round((float)(from & 0xFF) * (1.0F - t) + (float)(to & 0xFF) * t);
      int a = Math.round((float)(from >>> 24 & 0xFF) * (1.0F - t) + (float)(to >>> 24 & 0xFF) * t);
      return a << 24 | r << 16 | g << 8 | b;
   }

   private static int tintChannel(int original, int tint, float opacity) {
      float tinted = (float)(original * tint) / 255.0F;
      return Math.round((float)original * (1.0F - opacity) + tinted * opacity);
   }

   private static boolean isFirstPerson(ItemDisplayContext context) {
      return context == ItemDisplayContext.FIRST_PERSON_LEFT_HAND || context == ItemDisplayContext.FIRST_PERSON_RIGHT_HAND;
   }

   private static record ShieldRenderContext(Player player, ItemStack stack) {
   }
}
