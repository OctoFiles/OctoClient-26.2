package dev.beli.skylyrics.render;

import java.io.EOFException;
import java.io.IOException;
import java.net.ConnectException;
import java.net.SocketException;
import java.net.SocketTimeoutException;
import java.net.UnknownHostException;
import java.net.http.HttpTimeoutException;
import javax.imageio.IIOException;
import javax.net.ssl.SSLException;

final class CoverRetry {
   private static final long[] DELAYS_MS = new long[]{5000L, 15000L, 30000L, 60000L};
   static final int MAX_RETRIES = 30;

   private CoverRetry() {
   }

   static long delayMs(int attempt) {
      return DELAYS_MS[Math.min(Math.max(attempt, 1), DELAYS_MS.length) - 1];
   }

   static boolean temporaryStatus(int status) {
      return status >= 500 || status == 429 || status == 408 || status == 407;
   }

   static boolean temporary(Throwable failure) {
      for (Throwable t = failure; t != null; t = t.getCause() == t ? null : t.getCause()) {
         if (t instanceof IIOException) {
            return false;
         }
      }

      for (Throwable tx = failure; tx != null; tx = tx.getCause() == tx ? null : tx.getCause()) {
         if (tx instanceof CoverRetry.TemporaryFailure
            || tx instanceof ConnectException
            || tx instanceof UnknownHostException
            || tx instanceof SocketException
            || tx instanceof SocketTimeoutException
            || tx instanceof HttpTimeoutException
            || tx instanceof SSLException
            || tx instanceof EOFException) {
            return true;
         }
      }

      return false;
   }

   static final class TemporaryFailure extends IOException {
      TemporaryFailure(String message, Throwable cause) {
         super(message, cause);
      }
   }
}
