package com.nnpg.glazed.modules.main;

import com.nnpg.glazed.GlazedAddon;
import java.util.Arrays;
import java.util.List;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.settings.StringListSetting;
import meteordevelopment.meteorclient.systems.modules.Module;

public class AdminList extends Module {
   private final SettingGroup sgGeneral = this.settings.getDefaultGroup();
   public final Setting<List<String>> admins = this.sgGeneral
      .add(
         new StringListSetting.Builder()
            .name("admins")
            .description("List of admin names to be treated as whitelisted.")
            .defaultValue(Arrays.asList("drdonutt"))
            .build()
      );

   public AdminList() {
      super(GlazedAddon.CATEGORY, "admin-list", "List of administrators to be ignored by other modules.");
   }

   public boolean isAdmin(String name) {
      return !this.isActive() ? false : this.admins.get().stream().anyMatch(admin -> admin.equalsIgnoreCase(name));
   }
}
