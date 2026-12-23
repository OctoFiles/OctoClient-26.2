package dev.octoclient.menu

import androidx.compose.runtime.internal.StabilityInferred

@StabilityInferred(parameters = 1)
data class StudioEntry(id: String, title: String, description: String, hint: String) {
   @JvmField
   @JvmStatic
   public int $stable;

   public final val id: String
   public final val title: String
   public final val description: String
   public final val hint: String

   init {
      this.id = id;
      this.title = title;
      this.description = description;
      this.hint = hint;
   }

   public operator fun component1(): String {
      return this.id;
   }

   public operator fun component2(): String {
      return this.title;
   }

   public operator fun component3(): String {
      return this.description;
   }

   public operator fun component4(): String {
      return this.hint;
   }

   public fun copy(id: String, title: String, description: String, hint: String): StudioEntry {
      return new StudioEntry(id, title, description, hint);
   }

   public override fun toString(): String {
      return "StudioEntry(id=" + this.id + ", title=" + this.title + ", description=" + this.description + ", hint=" + this.hint + ")";
   }

   public override fun hashCode(): Int {
      return ((this.id.hashCode() * 31 + this.title.hashCode()) * 31 + this.description.hashCode()) * 31 + this.hint.hashCode();
   }

   public override operator fun equals(other: Any?): Boolean {
      if (this === other) {
         return true;
      } else if (other !is StudioEntry) {
         return false;
      } else {
         var var2: StudioEntry = other as StudioEntry;
         if (!(this.id == (other as StudioEntry).id)) {
            return false;
         } else if (!(this.title == var2.title)) {
            return false;
         } else if (!(this.description == var2.description)) {
            return false;
         } else {
            return this.hint == var2.hint;
         }
      }
   }
}
