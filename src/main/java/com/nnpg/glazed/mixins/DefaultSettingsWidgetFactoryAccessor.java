package com.nnpg.glazed.mixins;

import java.util.Map;
import meteordevelopment.meteorclient.gui.utils.SettingsWidgetFactory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin({SettingsWidgetFactory.class})
public interface DefaultSettingsWidgetFactoryAccessor {
   @Accessor("factories")
   Map<Class<?>, SettingsWidgetFactory.Factory> getFactories();
}
