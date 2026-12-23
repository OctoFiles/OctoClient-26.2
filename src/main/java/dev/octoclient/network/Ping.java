package dev.octoclient.network;

public record Ping(String uuid, String name, String dimension, double x, double y, double z, String kind, String label, String icon, long createdAt) {
   public String key() {
      return this.uuid + "@" + this.createdAt + "@" + Math.round(this.x * 8.0) + "," + Math.round(this.y * 8.0) + "," + Math.round(this.z * 8.0);
   }
}
