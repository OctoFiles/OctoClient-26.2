package dev.octoclient.integration.oneconfig

private data class CatalogRowInfo(title: String, total: Int, active: Int, sample: String) {
   public final val title: String
   public final val total: Int
   public final val active: Int
   public final val sample: String

   init {
      this.title = title;
      this.total = total;
      this.active = active;
      this.sample = sample;
   }

   public operator fun component1(): String {
      return this.title;
   }

   public operator fun component2(): Int {
      return this.total;
   }

   public operator fun component3(): Int {
      return this.active;
   }

   public operator fun component4(): String {
      return this.sample;
   }

   public fun copy(title: String, total: Int, active: Int, sample: String): CatalogRowInfo {
      return new CatalogRowInfo(title, total, active, sample);
   }

   public override fun toString(): String {
      return "CatalogRowInfo(title=" + this.title + ", total=" + this.total + ", active=" + this.active + ", sample=" + this.sample + ")";
   }

   public override fun hashCode(): Int {
      return ((this.title.hashCode() * 31 + Integer.hashCode(this.total)) * 31 + Integer.hashCode(this.active)) * 31 + this.sample.hashCode();
   }

   public override operator fun equals(other: Any?): Boolean {
      if (this === other) {
         return true;
      } else if (other !is CatalogRowInfo) {
         return false;
      } else {
         var var2: CatalogRowInfo = other as CatalogRowInfo;
         if (!(this.title == (other as CatalogRowInfo).title)) {
            return false;
         } else if (this.total != var2.total) {
            return false;
         } else if (this.active != var2.active) {
            return false;
         } else {
            return this.sample == var2.sample;
         }
      }
   }
}
