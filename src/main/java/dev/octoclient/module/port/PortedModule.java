package dev.octoclient.module.port;

import dev.octoclient.module.Module;

public final class PortedModule extends Module {
   public PortedModule(PortedModules.Entry entry) {
      super(entry.name(), entry.description(), entry.category(), '•');
      if (entry.section() != null) {
         this.withSection(entry.section());
      }
   }
}
