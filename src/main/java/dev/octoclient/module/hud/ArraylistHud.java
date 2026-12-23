package dev.octoclient.module.hud;

import dev.octoclient.module.Module;
import dev.octoclient.module.ModuleCategory;
import dev.octoclient.module.ModuleManager;
import dev.octoclient.module.render.ToggleAnimations;
import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.ui.Theme;
import dev.octoclient.util.Anim;
import dev.octoclient.util.Draw;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public class ArraylistHud extends HudModule {
   private static final int[] RANK_COLORS = new int[]{-1, -6052957, -9211021, -11382190, -12961222};
   private final BooleanSetting lowerCase = new BooleanSetting("Lowercase", "Render names in lowercase", false);
   private final Map<String, Float> slideAnimations = new HashMap<>();
   private final List<Module> enabled = new ArrayList<>();
   private final Set<String> liveNames = new HashSet<>();
   private int enabledSignature;
   private ToggleAnimations animationsModule;

   public ArraylistHud() {
      super("Arraylist", "Enabled modules list", 'L');
      this.addSetting(this.lowerCase);
      this.x = 210.0F;
      this.y = 4.0F;
   }

   @Override
   public void render(HudDrawContext ctx, float tickDelta) {
      ToggleAnimations animModule = this.animationsModule;
      if (animModule == null) {
         this.animationsModule = animModule = ModuleManager.get().byName("Toggle Animations", ToggleAnimations.class).orElse(null);
      }

      boolean animate = animModule == null || animModule.isEnabled();
      ToggleAnimations.Style style = animModule == null ? ToggleAnimations.Style.SLIDE : ToggleAnimations.Style.of(animModule.transitionStyle());
      float rate = 0.4F * (animModule == null ? 1.0F : animModule.speedMultiplier());
      int signature = 17;
      this.enabled.clear();

      for (Module module : ModuleManager.get().getModules()) {
         if (module.isEnabled() && module.getCategory() != ModuleCategory.SETTINGS && module.getCategory() != ModuleCategory.HUD) {
            this.enabled.add(module);
            signature = signature * 31 + module.getName().hashCode();
         }
      }

      if (signature != this.enabledSignature) {
         this.enabledSignature = signature;
         this.enabled.sort(Comparator.<Module>comparingInt(m -> ctx.textWidth(m.getName())).reversed());
         this.liveNames.clear();

         for (Module modulex : this.enabled) {
            this.liveNames.add(modulex.getName());
         }

         this.slideAnimations.keySet().retainAll(this.liveNames);
      }

      if (this.enabled.isEmpty()) {
         this.slideAnimations.clear();
         this.width = 0.0F;
         this.height = 0.0F;
      } else {
         int lineH = ctx.textHeight() + 3;
         int padX = 8;
         int gap = 2;
         float right = this.x + this.width;
         float cy = this.y;
         int maxW = 0;
         int index = 0;

         for (Module modulex : this.enabled) {
            String text = this.lowerCase.isEnabled() ? modulex.getName().toLowerCase(Locale.ROOT) : modulex.getName();
            int entryW = ctx.textWidth(text) + padX * 2 + 3;
            maxW = Math.max(maxW, entryW);
            float anim = this.slideAnimations.getOrDefault(modulex.getName(), animate ? 0.0F : 1.0F);
            anim = Anim.approach(anim, 1.0F, rate, tickDelta);
            this.slideAnimations.put(modulex.getName(), anim);
            float eased = Anim.easeOut(anim);
            float scale = 1.0F;
            float ex;
            switch (style) {
               case FADE:
                  ex = right - (float)entryW;
                  break;
               case POP:
                  ex = right - (float)entryW;
                  scale = Anim.lerp(0.7F, 1.0F, Anim.easeOutBack(anim));
                  break;
               default:
                  ex = right - (float)entryW + (1.0F - eased) * (float)(entryW + 6);
            }

            int alpha = (int)(Anim.clamp01(anim) * 255.0F);
            if (style == ToggleAnimations.Style.POP) {
               ctx.gfx.pose().pushMatrix();
               ctx.gfx.pose().translate(right, cy + (float)lineH / 2.0F);
               ctx.gfx.pose().scale(scale, scale);
               ctx.gfx.pose().translate(-right, -(cy + (float)lineH / 2.0F));
            }

            this.drawPanel(ctx, (int)ex, (int)cy, entryW, lineH, 4, PX_PANEL_TINT, 0.9F, 0.0F, 70);
            int rank = Math.min(index++, RANK_COLORS.length - 1);
            int dotColor = this.color();
            Draw.shapeF(ctx.gfx, ex + 4.0F, cy + (float)lineH / 2.0F - 1.5F, 3.0F, 3.0F, 1.5F, Theme.withAlpha(dotColor, alpha));
            ctx.fill(ex + (float)entryW - 3.0F, cy + 1.5F, ex + (float)entryW - 1.5F, cy + (float)lineH - 1.5F, Theme.withAlpha(dotColor, alpha));
            pxText(ctx, text, ex + (float)padX, cy + 2.0F, Theme.withAlpha(PX_TEXT, alpha));
            if (style == ToggleAnimations.Style.POP) {
               ctx.gfx.pose().popMatrix();
            }

            cy += (float)(lineH + gap);
         }

         this.width = (float)maxW;
         this.height = cy - this.y - (float)gap;
      }
   }
}
