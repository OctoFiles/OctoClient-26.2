package dev.octoclient.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.octoclient.module.render.TabEditor;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.PlayerTabOverlay;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(
   value = {PlayerTabOverlay.class},
   priority = 900
)
public abstract class TabEditorOverlayMixin {
   @ModifyExpressionValue(
      method = {"extractRenderState"},
      at = {@At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/gui/components/PlayerTabOverlay;getPlayerInfos()Ljava/util/List;"
      )}
   )
   private List<PlayerInfo> octoclient$arrangeEntries(List<PlayerInfo> entries) {
      return TabEditor.arrangeEntries(entries);
   }

   @ModifyExpressionValue(
      method = {"extractRenderState"},
      at = {@At(
         value = "FIELD",
         opcode = 180,
         target = "Lnet/minecraft/client/gui/components/PlayerTabOverlay;header:Lnet/minecraft/network/chat/Component;"
      )}
   )
   private Component octoclient$hideHeader(Component header) {
      return TabEditor.hidesHeader() ? null : header;
   }

   @ModifyExpressionValue(
      method = {"extractRenderState"},
      at = {@At(
         value = "FIELD",
         opcode = 180,
         target = "Lnet/minecraft/client/gui/components/PlayerTabOverlay;footer:Lnet/minecraft/network/chat/Component;"
      )}
   )
   private Component octoclient$hideFooter(Component footer) {
      return TabEditor.hidesFooter() ? null : footer;
   }

   @ModifyExpressionValue(
      method = {"extractRenderState"},
      at = {@At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/multiplayer/ClientPacketListener;onlineMode()Z"
      )}
   )
   private boolean octoclient$playerHeads(boolean shown) {
      return TabEditor.showsPlayerHeads(shown);
   }

   @ModifyArg(
      method = {"extractRenderState"},
      at = {@At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;fill(IIIII)V",
         ordinal = 2
      )},
      index = 4
   )
   private int octoclient$slotBackground(int color) {
      return TabEditor.slotBackground(color);
   }

   @WrapOperation(
      method = {"extractRenderState"},
      at = {@At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;text(Lnet/minecraft/client/gui/Font;Lnet/minecraft/network/chat/Component;III)V"
      )}
   )
   private void octoclient$nameShadow(GuiGraphicsExtractor graphics, Font font, Component name, int x, int y, int color, Operation<Void> original) {
      if (TabEditor.drawsNameShadow()) {
         original.call(new Object[]{graphics, font, name, x, y, color});
      } else {
         graphics.text(font, name, x, y, color, false);
      }
   }

   @Inject(
      method = {"extractPingIcon"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void octoclient$ping(GuiGraphicsExtractor graphics, int slotWidth, int xo, int yo, PlayerInfo info, CallbackInfo ci) {
      if (TabEditor.hidesPing()) {
         ci.cancel();
      } else {
         if (TabEditor.showsPingAsNumber()) {
            Font font = Minecraft.getInstance().font;
            String text = Math.max(0, info.getLatency()) + "ms";
            int x = xo + slotWidth - font.width(text) - 1;
            graphics.text(font, text, x, yo, -1, true);
            ci.cancel();
         }
      }
   }
}
