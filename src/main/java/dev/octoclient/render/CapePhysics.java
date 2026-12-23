package dev.octoclient.render;

final class CapePhysics {
   private CapePhysics() {
   }

   static CapePhysics.Mode mode(String value) {
      return switch (value) {
         case "Simulation" -> CapePhysics.Mode.SIMULATION;
         case "Simulation V2" -> CapePhysics.Mode.SIMULATION_V2;
         case "Dungeons" -> CapePhysics.Mode.DUNGEONS;
         default -> CapePhysics.Mode.CLASSIC;
      };
   }

   static CapePhysics.Simulation create(String movement, int partCount) {
      CapePhysics.Simulation simulation = (CapePhysics.Simulation)(switch (mode(movement)) {
         case SIMULATION -> new CapePhysics.StickSimulation();
         case SIMULATION_V2 -> new CapePhysics.StickSimulation3d();
         case DUNGEONS -> new CapePhysics.StickSimulationDungeons();
         default -> null;
      });
      if (simulation != null) {
         simulation.init(partCount);
      }

      return simulation;
   }

   static enum Mode {
      CLASSIC,
      SIMULATION,
      SIMULATION_V2,
      DUNGEONS;
   }

   abstract static class Simulation {
      float[] x = new float[0];
      float[] y = new float[0];
      float[] z = new float[0];
      private float[] prevX = new float[0];
      private float[] prevY = new float[0];
      private float[] prevZ = new float[0];
      private final int numIterations;
      float gravityX;
      float gravityY = -1.0F;
      float gravityZ;
      float gravity;
      boolean sneaking;
      private float dirX;
      private float dirY;
      private float dirZ;

      Simulation(int numIterations) {
         this.numIterations = numIterations;
      }

      boolean init(int partCount) {
         boolean resized = this.x.length != partCount;
         if (resized) {
            this.x = new float[partCount];
            this.y = new float[partCount];
            this.z = new float[partCount];
            this.prevX = new float[partCount];
            this.prevY = new float[partCount];
            this.prevZ = new float[partCount];
         }

         for (int i = 0; i < partCount; i++) {
            this.y[i] = (float)(-i);
         }

         return resized;
      }

      boolean empty() {
         return this.x.length < 2;
      }

      void setGravityDirection(float gx, float gy, float gz) {
         this.gravityX = gx;
         this.gravityY = gy;
         this.gravityZ = gz;
      }

      void move(float dx, float dy, float dz) {
         this.prevX[0] = this.x[0];
         this.prevY[0] = this.y[0];
         this.prevZ[0] = this.z[0];
         this.x[0] = this.x[0] + dx;
         this.y[0] = this.y[0] + dy;
         this.z[0] = this.z[0] + dz;
      }

      void applyGravity() {
         float fall = this.gravity * 0.05F;

         for (int i = 1; i < this.x.length; i++) {
            this.prevX[i] = this.x[i];
            this.prevY[i] = this.y[i];
            this.prevZ[i] = this.z[i];
            this.x[i] = this.x[i] + this.gravityX * fall;
            this.y[i] = this.y[i] + this.gravityY * fall;
            this.z[i] = this.z[i] + this.gravityZ * fall;
         }
      }

      void preventClipping() {
         for (int i = 1; i < this.x.length; i++) {
            if (this.x[i] - this.x[0] > 0.0F) {
               this.x[i] = this.x[0];
            }

            float t = (float)i / (float)this.x.length;
            float maxZ = t * t * 5.0F;
            float offset = this.z[0] - this.z[i];
            if (offset > maxZ) {
               this.z[i] = this.z[0] - maxZ;
            }

            if (offset < -maxZ) {
               this.z[i] = this.z[0] + maxZ;
            }
         }
      }

      void applyMotion() {
         for (int i = 0; i < this.numIterations; i++) {
            for (int a = this.x.length - 2; a >= 0; a--) {
               this.direction(a, a + 1);
               this.separate(a, a + 1);
            }
         }
      }

      void limitLength() {
         for (int a = 0; a < this.x.length - 1; a++) {
            this.direction(a, a + 1);
            this.x[a + 1] = this.x[a] - this.dirX;
            this.y[a + 1] = this.y[a] - this.dirY;
            this.z[a + 1] = this.z[a] - this.dirZ;
         }
      }

      void preventSelfClipping(int maxRuns) {
         int runs = 0;

         boolean clipped;
         do {
            clipped = false;

            for (int a = 0; a < this.x.length; a++) {
               for (int b = a + 1; b < this.x.length; b++) {
                  float dx = this.x[a] - this.x[b];
                  float dy = this.y[a] - this.y[b];
                  float dz = this.z[a] - this.z[b];
                  if (dx * dx + dy * dy + dz * dz < 0.99F) {
                     clipped = true;
                     runs++;
                     this.direction(a, b);
                     this.separate(a, b);
                  }
               }
            }
         } while (clipped && runs < maxRuns);
      }

      void preventHardBend(int i, float maxBend) {
         float abx = this.x[i - 1] - this.x[i];
         float aby = this.y[i - 1] - this.y[i];
         float cbx = this.x[i - 1] - this.x[i + 1];
         float cby = this.y[i - 1] - this.y[i + 1];
         float dot = abx * cbx + aby * cby;
         float cross = abx * cby - aby * cbx;
         double angle = Math.atan2((double)cross, (double)dot) * 180.0 / Math.PI;
         if (angle < (double)(-maxBend)) {
            this.swing(i, -maxBend * 2.0F);
         }

         if (angle > (double)maxBend) {
            this.swing(i, maxBend * 2.0F);
         }
      }

      private void swing(int i, float deg) {
         float ox = this.x[i] - this.x[i - 1];
         float oy = this.y[i] - this.y[i - 1];
         float oz = this.z[i] - this.z[i - 1];
         double rad = Math.toRadians((double)deg);
         float cos = (float)Math.cos(rad);
         float sin = (float)Math.sin(rad);
         this.x[i + 1] = cos * ox - sin * oy + this.x[i];
         this.y[i + 1] = sin * ox + cos * oy + this.y[i];
         this.z[i + 1] = oz + this.z[i];
      }

      private void separate(int a, int b) {
         float cx = (this.x[a] + this.x[b]) / 2.0F;
         float cy = (this.y[a] + this.y[b]) / 2.0F;
         float cz = (this.z[a] + this.z[b]) / 2.0F;
         if (a != 0) {
            this.x[a] = cx + this.dirX / 2.0F;
            this.y[a] = cy + this.dirY / 2.0F;
            this.z[a] = cz + this.dirZ / 2.0F;
         }

         this.x[b] = cx - this.dirX / 2.0F;
         this.y[b] = cy - this.dirY / 2.0F;
         this.z[b] = cz - this.dirZ / 2.0F;
      }

      private void direction(int a, int b) {
         this.dirX = this.x[a] - this.x[b];
         this.dirY = this.y[a] - this.y[b];
         this.dirZ = this.z[a] - this.z[b];
         float length = (float)Math.sqrt((double)(this.dirX * this.dirX + this.dirY * this.dirY + this.dirZ * this.dirZ));
         if (length < 1.0E-4F) {
            this.dirX = 0.0F;
            this.dirY = 0.0F;
            this.dirZ = 0.0F;
         } else {
            this.dirX /= length;
            this.dirY /= length;
            this.dirZ /= length;
         }
      }

      float lerpX(int index, float delta) {
         return this.prevX[index] + delta * (this.x[index] - this.prevX[index]);
      }

      float lerpY(int index, float delta) {
         return this.prevY[index] + delta * (this.y[index] - this.prevY[index]);
      }

      float lerpZ(int index, float delta) {
         return this.prevZ[index] + delta * (this.z[index] - this.prevZ[index]);
      }

      abstract void simulate();
   }

   static final class StickSimulation extends CapePhysics.Simulation {
      StickSimulation() {
         super(3);
      }

      @Override
      void setGravityDirection(float gx, float gy, float gz) {
         this.gravityX = gx;
         this.gravityY = gy;
      }

      void applyMovement(float dx, float dy, float dz) {
         this.move(dx, dy, 0.0F);
      }

      @Override
      void simulate() {
         this.applyGravity();
         this.preventClipping();
         this.preventHardBends();
         this.applyMotion();
         this.limitLength();
      }

      private void preventHardBends() {
         for (int i = this.x.length - 2; i >= 1; i--) {
            double angle = Math.atan2((double)(this.y[i + 1] - this.y[i]), (double)(this.x[i + 1] - this.x[i]))
               - Math.atan2((double)(this.y[i - 1] - this.y[i]), (double)(this.x[i - 1] - this.x[i]));
            angle *= 57.2958;
            if (angle > 360.0) {
               angle -= 360.0;
            }

            if (angle < -360.0) {
               angle += 360.0;
            }

            double abs = Math.abs(angle);
            if (abs < 175.0) {
               this.replace(i, angle, 176.0);
            }

            if (abs > 185.0) {
               this.replace(i, angle, 184.0);
            }
         }
      }

      private void replace(int i, double angle, double target) {
         double theta = target / 57.2958;
         float px = this.x[i - 1] - this.x[i];
         float py = this.y[i - 1] - this.y[i];
         if (angle < 0.0) {
            theta *= -1.0;
         }

         float cos = (float)Math.cos(theta);
         float sin = (float)Math.sin(theta);
         this.x[i + 1] = px * cos - py * sin + this.x[i];
         this.y[i + 1] = px * sin + py * cos + this.y[i];
      }
   }

   static final class StickSimulation3d extends CapePhysics.Simulation {
      private static final float MAX_BEND = 20.0F;

      StickSimulation3d() {
         super(3);
      }

      @Override
      boolean init(int partCount) {
         boolean resized = super.init(partCount);

         for (int i = 0; i < partCount; i++) {
            this.x[i] = (float)(-i);
         }

         return resized;
      }

      @Override
      void setGravityDirection(float gx, float gy, float gz) {
         this.gravityX = gx;
         this.gravityY = gy;
         this.gravityZ = gz;
      }

      void applyMovement(float dx, float dy, float dz) {
         this.move(dx, dy, dz);
      }

      @Override
      void simulate() {
         this.applyGravity();
         this.preventClipping();
         this.preventSelfClipping(32);
         this.applyMotion();
         this.preventSelfClipping(32);

         for (int i = 1; i < this.x.length - 2; i++) {
            this.preventHardBend(i, 20.0F);
         }

         this.limitLength();
      }
   }

   static final class StickSimulationDungeons extends CapePhysics.Simulation {
      StickSimulationDungeons() {
         super(30);
      }

      @Override
      void setGravityDirection(float gx, float gy, float gz) {
         this.gravityX = gx;
         this.gravityY = gy;
         this.gravityZ = gz;
      }

      void applyMovement(float dx, float dy, float dz) {
         this.move(dx, dy, dz);
      }

      @Override
      void simulate() {
         this.applyGravity();
         this.preventClipping();
         this.applyMotion();

         for (int i = 1; i < this.x.length - 1; i++) {
            this.preventHardBend(i, i == this.x.length / 2 ? 20.0F : 0.0F);
         }

         this.preventSelfClipping(10);
         this.limitLength();
      }
   }
}
