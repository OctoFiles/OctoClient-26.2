package dev.octoclient.integration.oneconfig

private data class Face(left: Int, top: Int, width: Int, height: Int) {
   public final val left: Int
   public final val top: Int
   public final val width: Int
   public final val height: Int

   init {
      this.left = left;
      this.top = top;
      this.width = width;
      this.height = height;
   }

   public operator fun component1(): Int {
      return this.left;
   }

   public operator fun component2(): Int {
      return this.top;
   }

   public operator fun component3(): Int {
      return this.width;
   }

   public operator fun component4(): Int {
      return this.height;
   }

   public fun copy(left: Int, top: Int, width: Int, height: Int): Face {
      return new Face(left, top, width, height);
   }

   public override fun toString(): String {
      return "Face(left=" + this.left + ", top=" + this.top + ", width=" + this.width + ", height=" + this.height + ")";
   }

   public override fun hashCode(): Int {
      return ((Integer.hashCode(this.left) * 31 + Integer.hashCode(this.top)) * 31 + Integer.hashCode(this.width)) * 31 + Integer.hashCode(this.height);
   }

   public override operator fun equals(other: Any?): Boolean {
      if (this === other) {
         return true;
      } else if (other !is Face) {
         return false;
      } else {
         var var2: Face = other as Face;
         if (this.left != (other as Face).left) {
            return false;
         } else if (this.top != var2.top) {
            return false;
         } else if (this.width != var2.width) {
            return false;
         } else {
            return this.height == var2.height;
         }
      }
   }
}
