package dev.octoclient.config;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

public final class ShareCode {
   public static final String PREFIX = "OCTOSETUP1:";
   private static final int MAX_CODE = 4194304;
   private static final int MAX_JSON = 8388608;

   private ShareCode() {
   }

   public static String encode(String json) {
      try {
         ByteArrayOutputStream buffer = new ByteArrayOutputStream();

         try (GZIPOutputStream gzip = new GZIPOutputStream(buffer)) {
            gzip.write(json.getBytes(StandardCharsets.UTF_8));
         }

         return "OCTOSETUP1:" + Base64.getUrlEncoder().withoutPadding().encodeToString(buffer.toByteArray());
      } catch (IOException var7) {
         throw new IllegalStateException("Could not encode the setup", var7);
      }
   }

   public static String decode(String code) {
      if (code != null && !code.isBlank()) {
         String text = code.strip();
         if (text.startsWith("{")) {
            checkSize(text.getBytes(StandardCharsets.UTF_8).length);
            return text;
         } else if (!text.startsWith("OCTOSETUP1:")) {
            throw new IllegalArgumentException("This is not an OctoClient setup code.");
         } else {
            String payload = text.substring("OCTOSETUP1:".length()).replaceAll("\\s+", "");
            if (payload.isEmpty()) {
               throw new IllegalArgumentException("The setup code is empty.");
            } else if (payload.length() > 4194304) {
               throw new IllegalArgumentException("The setup code is too large.");
            } else {
               byte[] packed;
               try {
                  packed = Base64.getUrlDecoder().decode(payload);
               } catch (IllegalArgumentException var11) {
                  throw new IllegalArgumentException("The setup code is damaged or incomplete.", var11);
               }

               try {
                  String var9;
                  try (GZIPInputStream gzip = new GZIPInputStream(new ByteArrayInputStream(packed))) {
                     ByteArrayOutputStream buffer = new ByteArrayOutputStream();
                     byte[] chunk = new byte[8192];
                     int total = 0;

                     int read;
                     while ((read = gzip.read(chunk)) > 0) {
                        total += read;
                        if (total > 8388608) {
                           throw new IllegalArgumentException("The setup code is too large.");
                        }

                        buffer.write(chunk, 0, read);
                     }

                     var9 = buffer.toString(StandardCharsets.UTF_8);
                  }

                  return var9;
               } catch (IOException var13) {
                  throw new IllegalArgumentException("The setup code is damaged or incomplete.", var13);
               }
            }
         }
      } else {
         throw new IllegalArgumentException("The clipboard is empty.");
      }
   }

   private static void checkSize(int bytes) {
      if (bytes > 8388608) {
         throw new IllegalArgumentException("The setup document is too large.");
      }
   }
}
