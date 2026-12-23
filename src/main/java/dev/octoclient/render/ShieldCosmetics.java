package dev.octoclient.render;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.octoclient.module.cosmetics.CosmeticCatalog;
import dev.octoclient.module.cosmetics.CosmeticPreviewState;
import dev.octoclient.network.CosmeticLoadout;
import dev.octoclient.network.CosmeticSyncClient;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.special.ShieldSpecialRenderer;
import net.minecraft.client.renderer.special.SpecialModelRenderer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class ShieldCosmetics {
   private static final ThreadLocal<ShieldCosmetics.FirstPersonShield> FIRST_PERSON = new ThreadLocal<>();
   private static final ThreadLocal<CosmeticCatalog.Entry> THIRD_PERSON = new ThreadLocal<>();
   private static final boolean DEBUG_SHIELDS = Boolean.getBoolean("octoclient.debugShields");
   private static boolean debugLogged;

   private ShieldCosmetics() {
   }

   public static boolean hasShieldSkin(CosmeticLoadout loadout) {
      return loadout != null && !loadout.catalogSelection().isEmpty()
         ? CosmeticCatalog.fromSelection(loadout.catalogSelection()).stream().anyMatch(entry -> entry.type().equals("SHIELD"))
         : false;
   }

   public static CosmeticCatalog.Entry selectedShield(LivingEntity entity) {
      Minecraft client = Minecraft.getInstance();
      CosmeticLoadout loadout = entity == client.player
         ? CosmeticSyncClient.localLoadout()
         : (entity instanceof Player player ? CosmeticSyncClient.remoteLoadout(player.getUUID()) : CosmeticLoadout.EMPTY);
      return CosmeticCatalog.fromSelection(loadout.catalogSelection()).stream().filter(entry -> entry.type().equals("SHIELD")).findFirst().orElse(null);
   }

   public static void beginEntityRender(AvatarRenderState state) {
      CosmeticLoadout loadout;
      label22: {
         if (state instanceof CosmeticPreviewState preview && preview.octoclient$isCosmeticPreview()) {
            loadout = preview.octoclient$getCosmeticPreviewLoadout();
            break label22;
         }

         loadout = loadoutFor(state.id);
      }

      CosmeticCatalog.Entry entry = loadout == null
         ? null
         : CosmeticCatalog.fromSelection(loadout.catalogSelection()).stream().filter(candidate -> candidate.type().equals("SHIELD")).findFirst().orElse(null);
      if (entry == null) {
         THIRD_PERSON.remove();
      } else {
         THIRD_PERSON.set(entry);
      }
   }

   public static void endEntityRender() {
      THIRD_PERSON.remove();
   }

   private static CosmeticLoadout loadoutFor(int entityId) {
      Minecraft client = Minecraft.getInstance();
      if (client.player != null && entityId == client.player.getId()) {
         return CosmeticSyncClient.localLoadout();
      } else if (client.level == null) {
         return CosmeticLoadout.EMPTY;
      } else {
         return client.level.getEntity(entityId) instanceof Player player ? CosmeticSyncClient.remoteLoadout(player.getUUID()) : CosmeticLoadout.EMPTY;
      }
   }

   public static boolean submitThirdPersonShield(SpecialModelRenderer renderer, PoseStack pose, SubmitNodeCollector collector, int light) {
      CosmeticCatalog.Entry entry = THIRD_PERSON.get();
      return renderer instanceof ShieldSpecialRenderer && entry != null;
   }

   public static boolean replacesThirdPersonShield(LivingEntity entity, ItemStack stack, ItemDisplayContext context) {
      return false;
   }

   public static void beginItemRender(LivingEntity entity, ItemStack stack, ItemDisplayContext context) {
      if (DevCapture.hideShield()) {
         FIRST_PERSON.remove();
      } else {
         if (stack.is(Items.SHIELD) && isFirstPerson(context)) {
            CosmeticCatalog.Entry entry = selectedShield(entity);
            if (entry != null) {
               FIRST_PERSON.set(new ShieldCosmetics.FirstPersonShield(entry));
               if (DEBUG_SHIELDS && !debugLogged) {
                  debugLogged = true;
                  System.out.println("[OctoClient] first-person shield selected: " + entry.key() + " context=" + context);
               }

               return;
            }
         }

         FIRST_PERSON.remove();
      }
   }

   public static void endItemRender() {
      FIRST_PERSON.remove();
   }

   public static boolean shouldMirrorFirstPersonSideAngle() {
      ShieldCosmetics.FirstPersonShield render = FIRST_PERSON.get();
      return render != null && CatalogCosmeticRenderer.isRoundShield(render.entry);
   }

   public static boolean submitFirstPersonShield(PoseStack pose, SubmitNodeCollector collector, int light) {
      ShieldCosmetics.FirstPersonShield render = FIRST_PERSON.get();
      if (render == null) {
         return false;
      } else if (render.submitted) {
         return render.handled;
      } else {
         render.submitted = true;
         render.handled = CatalogCosmeticRenderer.renderItemShield(render.entry, pose, collector, light, true);
         if (DEBUG_SHIELDS) {
            System.out.println("[OctoClient] first-person shield submit: " + render.entry.key() + " handled=" + render.handled);
         }

         return render.handled;
      }
   }

   private static boolean isFirstPerson(ItemDisplayContext context) {
      return context == ItemDisplayContext.FIRST_PERSON_LEFT_HAND || context == ItemDisplayContext.FIRST_PERSON_RIGHT_HAND;
   }

   private static final class FirstPersonShield {
      private final CosmeticCatalog.Entry entry;
      private boolean submitted;
      private boolean handled;

      private FirstPersonShield(CosmeticCatalog.Entry entry) {
         this.entry = entry;
      }
   }
}
