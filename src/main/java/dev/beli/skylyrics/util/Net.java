package dev.beli.skylyrics.util;

import java.io.IOException;
import java.io.InputStream;
import java.net.Inet4Address;
import java.net.Inet6Address;
import java.net.InetAddress;
import java.net.URI;
import java.net.UnknownHostException;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.net.http.HttpClient.Redirect;
import java.net.http.HttpResponse.BodyHandler;
import java.net.http.HttpResponse.BodyHandlers;
import java.net.http.HttpResponse.BodySubscriber;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.Flow.Subscription;
import java.util.function.BiPredicate;
import org.jspecify.annotations.Nullable;

public final class Net {
   public static final int MAX_HOPS = 5;
   public static final String USER_AGENT = "BelisSkyLyrics (https://github.com/arbelonson-source/belis-skylyrics)";

   private Net() {
   }

   public static boolean isLocal(InetAddress a) {
      if (!a.isAnyLocalAddress() && !a.isLoopbackAddress() && !a.isLinkLocalAddress() && !a.isSiteLocalAddress() && !a.isMulticastAddress()) {
         byte[] b = a.getAddress();
         if (a instanceof Inet4Address) {
            return localV4(b[0] & 255, b[1] & 255, b[2] & 255);
         } else {
            if (a instanceof Inet6Address) {
               if ((b[0] & 254) == 252) {
                  return true;
               }

               boolean compat = true;

               for (int i = 0; i < 12; i++) {
                  compat &= b[i] == 0;
               }

               boolean nat64 = (b[0] & 255) == 0 && (b[1] & 255) == 100 && (b[2] & 255) == 255 && (b[3] & 255) == 155;
               boolean nat64Local = nat64 && b[4] == 0 && b[5] == 1;

               for (int i = 4; i < 12; i++) {
                  nat64 &= b[i] == 0;
               }

               if (nat64Local) {
                  return true;
               }

               if (compat || nat64) {
                  return v4Local(b[12], b[13], b[14], b[15]);
               }

               if ((b[0] & 255) == 32 && (b[1] & 255) == 2) {
                  return v4Local(b[2], b[3], b[4], b[5]);
               }

               if (b[0] == 32 && b[1] == 1 && b[2] == 0 && b[3] == 0) {
                  return v4Local(b[4], b[5], b[6], b[7]) || v4Local((byte)(~b[12]), (byte)(~b[13]), (byte)(~b[14]), (byte)(~b[15]));
               }
            }

            return false;
         }
      } else {
         return true;
      }
   }

   private static boolean v4Local(byte a, byte b, byte c, byte d) {
      return localV4(a & 255, b & 255, c & 255) || isLocalAddr4(a, b, c, d);
   }

   private static boolean isLocalAddr4(byte a, byte b, byte c, byte d) {
      try {
         InetAddress x = InetAddress.getByAddress(new byte[]{a, b, c, d});
         return x.isAnyLocalAddress() || x.isLoopbackAddress() || x.isLinkLocalAddress() || x.isSiteLocalAddress() || x.isMulticastAddress();
      } catch (UnknownHostException var5) {
         return true;
      }
   }

   private static boolean localV4(int a, int b, int c) {
      return a == 0
         || a == 100 && (b & 192) == 64
         || a == 192 && b == 0 && (c == 0 || c == 2)
         || a == 198 && (b == 18 || b == 19)
         || a == 198 && b == 51 && c == 100
         || a == 203 && b == 0 && c == 113
         || a >= 240;
   }

   public static boolean isLocalHost(String host) {
      return resolvesTo(host, true);
   }

   private static boolean resolvesTo(String host, boolean local) {
      if (host != null && !host.isEmpty()) {
         try {
            InetAddress[] all = InetAddress.getAllByName(host);

            for (InetAddress a : all) {
               if (isLocal(a) != local) {
                  return false;
               }
            }

            return all.length > 0;
         } catch (SecurityException | UnknownHostException var7) {
            return false;
         }
      } else {
         return false;
      }
   }

   public static boolean hopAllowed(boolean originLocal, URI from, URI to) {
      String scheme = to.getScheme();
      boolean https = "https".equalsIgnoreCase(scheme);
      if (!https && !"http".equalsIgnoreCase(scheme)) {
         return false;
      } else if (!https && "https".equalsIgnoreCase(from.getScheme())) {
         return false;
      } else {
         String host = to.getHost();
         if (host == null) {
            return false;
         } else if (originLocal) {
            return true;
         } else {
            try {
               for (InetAddress a : InetAddress.getAllByName(host)) {
                  if (isLocal(a)) {
                     return false;
                  }
               }

               return true;
            } catch (SecurityException | UnknownHostException var10) {
               return false;
            }
         }
      }
   }

   public static HttpResponse<InputStream> getFollowing(HttpClient http, URI start, Duration timeout) throws IOException, InterruptedException {
      boolean originLocal = start.getHost() != null && isLocalHost(start.getHost());
      return getFollowing(http, start, timeout, (from, to) -> hopAllowed(originLocal, from, to));
   }

   static HttpResponse<InputStream> getFollowing(HttpClient http, URI start, Duration timeout, BiPredicate<URI, URI> allowed) throws IOException, InterruptedException {
      return getFollowing(
         http,
         HttpRequest.newBuilder(start)
            .timeout(timeout)
            .header("User-Agent", "BelisSkyLyrics (https://github.com/arbelonson-source/belis-skylyrics)")
            .GET()
            .build(),
         allowed
      );
   }

   public static HttpResponse<InputStream> getFromSite(HttpClient http, HttpRequest first) throws IOException, InterruptedException {
      return getFollowing(http, first, (from, to) -> hopAllowed(false, from, to));
   }

   static HttpResponse<InputStream> getFollowing(HttpClient http, HttpRequest first, BiPredicate<URI, URI> allowed) throws IOException, InterruptedException {
      if (http.followRedirects() != Redirect.NEVER) {
         throw new IllegalArgumentException("the client must not follow redirects by itself");
      } else {
         HttpRequest request = first;

         for (int hop = 0; hop <= 5; hop++) {
            HttpResponse<InputStream> response = http.send(request, BodyHandlers.ofInputStream());
            int status = response.statusCode();
            if (status != 301 && status != 302 && status != 303 && status != 307 && status != 308) {
               return response;
            }

            response.body().close();
            URI uri = request.uri();
            String location = response.headers().firstValue("Location").orElse(null);

            URI next;
            try {
               next = location == null ? null : uri.resolve(location);
            } catch (IllegalArgumentException var11) {
               next = null;
            }

            if (next == null || !allowed.test(uri, next)) {
               throw new IOException("Refused a redirect to " + (next == null ? "nowhere" : next.getHost()));
            }

            request = HttpRequest.newBuilder(first, (name, value) -> true).uri(next).build();
         }

         throw new IOException("Too many redirects");
      }
   }

   public static InputStream closeAfter(InputStream in, Duration limit) {
      CompletableFuture.delayedExecutor(limit.toMillis(), TimeUnit.MILLISECONDS).execute(() -> {
         try {
            in.close();
         } catch (IOException var2) {
         }
      });
      return in;
   }

   public static <T> BodyHandler<T> bodyWithin(BodyHandler<T> handler, Duration limit) {
      return info -> new Net.Within<>(handler.apply(info), limit);
   }

   public static <T> BodyHandler<T> bodyAtMost(BodyHandler<T> handler, long max) {
      return info -> new Net.AtMost<>(handler.apply(info), max);
   }

   public static String readText(InputStream in, int max) throws IOException {
      byte[] bytes = in.readNBytes(max + 1);
      if (bytes.length > max) {
         throw new IOException("The reply is bigger than " + max + " bytes");
      } else {
         return new String(bytes, StandardCharsets.UTF_8);
      }
   }

   private static final class AtMost<T> implements BodySubscriber<T> {
      private final BodySubscriber<T> inner;
      private final long max;
      private long seen;
      private boolean over;
      @Nullable
      private Subscription subscription;

      AtMost(BodySubscriber<T> inner, long max) {
         this.inner = inner;
         this.max = max;
      }

      @Override
      public CompletionStage<T> getBody() {
         return this.inner.getBody();
      }

      @Override
      public void onSubscribe(Subscription s) {
         this.subscription = s;
         this.inner.onSubscribe(s);
      }

      public void onNext(List<ByteBuffer> item) {
         if (!this.over) {
            for (ByteBuffer b : item) {
               this.seen = this.seen + (long)b.remaining();
            }

            if (this.seen > this.max) {
               this.over = true;
               Subscription s = this.subscription;
               if (s != null) {
                  s.cancel();
               }

               this.inner.onError(new IOException("The reply is bigger than " + this.max + " bytes"));
            } else {
               this.inner.onNext(item);
            }
         }
      }

      @Override
      public void onError(Throwable failure) {
         if (!this.over) {
            this.inner.onError(failure);
         }
      }

      @Override
      public void onComplete() {
         if (!this.over) {
            this.inner.onComplete();
         }
      }
   }

   private static final class Within<T> implements BodySubscriber<T> {
      private final BodySubscriber<T> inner;
      private final CompletableFuture<T> body = new CompletableFuture<>();
      @Nullable
      private volatile Subscription subscription;

      Within(BodySubscriber<T> inner, Duration limit) {
         this.inner = inner;
         inner.getBody().whenComplete((value, failure) -> {
            if (failure != null) {
               this.body.completeExceptionally(failure);
            } else {
               this.body.complete((T)value);
            }
         });
         CompletableFuture<Void> timer = new CompletableFuture<Void>().orTimeout(limit.toMillis(), TimeUnit.MILLISECONDS);
         timer.whenComplete((ignored, late) -> {
            if (late != null && this.body.completeExceptionally(new HttpTimeoutException("The answer didn't come in within " + limit.toMillis() + " ms"))) {
               Subscription s = this.subscription;
               if (s != null) {
                  s.cancel();
               }
            }
         });
         this.body.whenComplete((value, failure) -> timer.complete(null));
      }

      @Override
      public CompletionStage<T> getBody() {
         return this.body;
      }

      @Override
      public void onSubscribe(Subscription s) {
         this.subscription = s;
         this.inner.onSubscribe(s);
         if (this.body.isCompletedExceptionally()) {
            s.cancel();
         }
      }

      public void onNext(List<ByteBuffer> item) {
         this.inner.onNext(item);
      }

      @Override
      public void onError(Throwable failure) {
         this.inner.onError(failure);
      }

      @Override
      public void onComplete() {
         this.inner.onComplete();
      }
   }
}
