package dev.beli.skylyrics.media;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import dev.beli.skylyrics.Tr;
import dev.beli.skylyrics.util.Leftovers;
import dev.beli.skylyrics.util.LogText;
import dev.beli.skylyrics.util.Net;
import dev.beli.skylyrics.util.PrivateFile;
import dev.beli.skylyrics.util.SafeFile;
import java.io.Closeable;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.UncheckedIOException;
import java.net.BindException;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.SocketException;
import java.net.SocketTimeoutException;
import java.net.URI;
import java.net.URLDecoder;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpRequest.BodyPublishers;
import java.net.http.HttpRequest.Builder;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFileAttributeView;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Base64.Encoder;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Future;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BooleanSupplier;
import java.util.function.IntConsumer;
import java.util.function.LongSupplier;
import java.util.function.Supplier;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class SpotifyWebSource implements MediaSource {
   private static final Logger LOG = LoggerFactory.getLogger("SkyLyrics");
   public static final String KEY = "spotify-web";
   public static final int PORT = 43827;
   public static final String REDIRECT = "http://127.0.0.1:43827/callback";
   public static final String DASHBOARD = "https://developer.spotify.com/dashboard";
   static final String SCOPES = "user-read-currently-playing user-read-playback-state user-modify-playback-state user-library-read playlist-read-private playlist-read-collaborative";
   static final String LIBRARY_SCOPES = "user-library-read playlist-read-private";
   private static final String ACCOUNTS = "https://accounts.spotify.com";
   private static final String API = "https://api.spotify.com/v1";
   private static final int LOGIN_TIMEOUT_MS = 300000;
   int loginTimeoutMs = 300000;
   static final long REQUEST_DEADLINE_NS = 10000000000L;
   static final int SOCKET_TIMEOUT_MS = 5000;
   static final Duration BODY_LIMIT = Duration.ofSeconds(20L);
   Duration bodyLimit = BODY_LIMIT;
   static final int MAX_REPLY = 4194304;
   private static final int MAX_CONNECTIONS = 8;
   private static final long EARLY_NS = 60000000000L;
   private static final Encoder B64 = Base64.getUrlEncoder().withoutPadding();
   private final Supplier<String> clientId;
   private final Path loginFile;
   private final SafeFile.Reader loginReader;
   private final SecureRandom random = new SecureRandom();
   @Nullable
   private volatile HttpClient httpClient;
   @Nullable
   private volatile String refreshToken;
   private volatile String tokenClient = "";
   private volatile String grantedScopes = "";
   @Nullable
   private String accessToken;
   private long signInGeneration;
   private final Object refreshLock = new Object();
   private long accessUntilNs;
   @Nullable
   volatile ServerSocket loginServer;
   private volatile String problem = "";
   private volatile Snapshot last = Snapshot.NOTHING;
   private long askedNs = System.nanoTime();
   private int failures;
   @Nullable
   private volatile IOException lastFailure;
   private long failDelayNs;
   private int recheck;
   private volatile boolean unnamedPlays;
   private volatile int afterPress;
   private volatile boolean pollNow = true;
   private final BooleanSupplier looking;
   private volatile long holdUntilNs = System.nanoTime();
   private final Object holdLock = new Object();
   private final SpotifyWebSource.StaleGuard staleGuard = new SpotifyWebSource.StaleGuard();
   private static final Pattern CLIENT_ID_IN_TEXT = Pattern.compile("(?<![0-9A-Za-z])[0-9a-fA-F]{32}(?![0-9A-Za-z])");
   int loginPort = 43827;
   private final ThreadPoolExecutor saver = savingThread();
   private static final long TOKEN_S = 3600L;
   private static final long MAX_TOKEN_S = 86400L;
   long[] otherLoginWaitsMs = new long[]{250L, 500L, 750L, 750L, 750L};
   SpotifyWebSource.Sleeper sleeper = Thread::sleep;
   @Nullable
   private SpotifyWebSource.Write pendingWrite;
   private final AtomicBoolean writing = new AtomicBoolean();
   volatile Runnable beforeSave = () -> {
   };
   volatile SafeFile.Remover remover = Files::deleteIfExists;
   volatile boolean forceSaves = true;
   static final int RECHECK_POLLS = 3;
   static final int AFTER_PRESS_POLLS = 3;
   private volatile long pressedAt;
   private String askedWith = "";
   private static final double MAX_EXACT = 9.007199E15F;
   private static final String PLAY = "/me/player/play";

   static SpotifyWebSource.NotSetUp notSetUp(String clientId) {
      return new SpotifyWebSource.NotSetUp(validClientId(clientId) ? Tr.t("Sign in to Spotify below") : Tr.t("Paste your Client ID first"));
   }

   void useHttp(HttpClient fake) {
      this.httpClient = fake;
   }

   private HttpClient http() {
      HttpClient c = this.httpClient;
      if (c == null) {
         synchronized (this) {
            c = this.httpClient;
            if (c == null) {
               this.httpClient = c = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(6L)).build();
            }
         }
      }

      return c;
   }

   public SpotifyWebSource(Supplier<String> clientId, Path loginFile) {
      this(clientId, loginFile, () -> true);
   }

   public SpotifyWebSource(Supplier<String> clientId, Path loginFile, BooleanSupplier looking) {
      this(clientId, loginFile, looking, f -> Files.readString(f, StandardCharsets.UTF_8));
   }

   SpotifyWebSource(Supplier<String> clientId, Path loginFile, BooleanSupplier looking, SafeFile.Reader loginReader) {
      this.clientId = clientId;
      this.loginFile = loginFile;
      this.looking = looking;
      this.loginReader = loginReader;
      this.load();
   }

   private String id() {
      String id = this.clientId.get();
      return id == null ? "" : id.strip();
   }

   public static boolean validClientId(String id) {
      return id != null && id.matches("[0-9a-fA-F]{32}");
   }

   public static String pastedClientId(String clipboard) {
      String pasted = clipboard.strip();
      String found = null;

      for (Matcher m = CLIENT_ID_IN_TEXT.matcher(pasted); m.find(); found = m.group()) {
         if (found != null && !found.equals(m.group())) {
            found = null;
            break;
         }
      }

      return found != null ? found : (pasted.length() > 64 ? pasted.substring(0, 64) : pasted);
   }

   public SpotifyWebSource.Account account() {
      String id = this.id();
      if (!validClientId(id)) {
         return SpotifyWebSource.Account.NO_CLIENT_ID;
      } else if (this.loginServer != null) {
         return SpotifyWebSource.Account.WAITING;
      } else {
         return this.refreshToken != null && id.equals(this.tokenClient) ? SpotifyWebSource.Account.SIGNED_IN : SpotifyWebSource.Account.SIGNED_OUT;
      }
   }

   public boolean canBrowse() {
      return this.account() == SpotifyWebSource.Account.SIGNED_IN && covers(this.grantedScopes, "user-library-read playlist-read-private");
   }

   static boolean covers(String granted, String needed) {
      List<String> have = List.of(granted.strip().split("\\s+"));

      for (String scope : needed.split(" ")) {
         if (!have.contains(scope)) {
            return false;
         }
      }

      return true;
   }

   public String problem() {
      return this.problem;
   }

   public synchronized String startLogin() throws IOException {
      String id = this.id();
      if (!validClientId(id)) {
         throw new IOException(Tr.t("Paste your Client ID first"));
      } else {
         this.cancelLogin();
         String verifier = B64.encodeToString(this.bytes(48));
         String state = B64.encodeToString(this.bytes(16));

         ServerSocket server;
         try {
            server = new ServerSocket(this.loginPort, 4, InetAddress.getByAddress(new byte[]{127, 0, 0, 1}));
         } catch (BindException var6) {
            throw new IOException(
               Tr.t("Spotify sign-in needs port %s, but another program is using it. Close the other game or app and try again", 43827), var6
            );
         }

         this.loginServer = server;
         this.problem = "";
         Thread thread = new Thread(() -> this.awaitBrowser(server, id, verifier, state), "SkyLyrics Spotify sign-in");
         thread.setDaemon(true);
         thread.start();
         return authorizeUrl(id, challenge(verifier), state);
      }
   }

   synchronized int boundLoginPort() {
      ServerSocket server = this.loginServer;
      return server == null ? -1 : server.getLocalPort();
   }

   public synchronized void cancelLogin() {
      ServerSocket server = this.loginServer;
      this.loginServer = null;
      if (server != null) {
         try {
            server.close();
         } catch (IOException var3) {
         }
      }
   }

   synchronized long signInGeneration() {
      return this.signInGeneration;
   }

   public void signOut() {
      synchronized (this) {
         this.signOutInMemory();
      }

      this.pollNow = true;

      try {
         this.saver.execute(this::flush);
      } catch (RejectedExecutionException var3) {
         this.flush();
      }
   }

   private static ThreadPoolExecutor savingThread() {
      ThreadPoolExecutor pool = new ThreadPoolExecutor(1, 1, 30L, TimeUnit.SECONDS, new LinkedBlockingQueue<>(), r -> {
         Thread t = new Thread(r, "SkyLyrics Spotify sign-in save");
         t.setDaemon(true);
         return t;
      });
      pool.allowCoreThreadTimeOut(true);
      return pool;
   }

   public boolean awaitSaved(long timeoutMs) {
      long deadline = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(Math.max(0L, timeoutMs));
      Future<?> done = null;

      try {
         done = this.saver.submit(() -> {
         });
      } catch (RejectedExecutionException var10) {
      }

      try {
         if (done != null) {
            done.get(Math.max(0L, deadline - System.nanoTime()), TimeUnit.NANOSECONDS);
         }

         while (this.fileChanging()) {
            if (System.nanoTime() - deadline >= 0L) {
               throw new TimeoutException();
            }

            Thread.sleep(5L);
         }

         return true;
      } catch (TimeoutException var7) {
         LOG.warn("The Spotify sign-in file was still being saved after {} ms; closing without waiting longer", timeoutMs);
         return false;
      } catch (InterruptedException var8) {
         Thread.currentThread().interrupt();
         return false;
      } catch (ExecutionException var9) {
         return true;
      }
   }

   private boolean fileChanging() {
      synchronized (this) {
         if (this.pendingWrite != null) {
            return true;
         }
      }

      return this.writing.get();
   }

   private synchronized void signOutInMemory() {
      this.cancelLogin();
      this.signInGeneration++;
      this.refreshToken = null;
      this.tokenClient = "";
      this.grantedScopes = "";
      this.accessToken = null;
      this.last = Snapshot.NOTHING;
      this.unnamedPlays = false;
      this.problem = "";
      this.pendingWrite = new SpotifyWebSource.Write(null);
   }

   private byte[] bytes(int n) {
      byte[] b = new byte[n];
      this.random.nextBytes(b);
      return b;
   }

   private void awaitBrowser(ServerSocket server, String id, String verifier, String state) {
      this.awaitBrowser(server, id, verifier, state, 5000);
   }

   void awaitBrowser(ServerSocket server, String id, String verifier, String state, int socketTimeoutMs) {
      long deadline = System.currentTimeMillis() + (long)this.loginTimeoutMs;
      AtomicBoolean claimed = new AtomicBoolean();
      AtomicInteger open = new AtomicInteger();
      AtomicInteger undecided = new AtomicInteger();
      AtomicReference<Thread> winner = new AtomicReference<>();

      try {
         try {
            ServerSocket var38 = server;

            try {
               while (true) {
                  long left = deadline - System.currentTimeMillis();
                  if (left <= 0L) {
                     throw new SocketTimeoutException();
                  }

                  server.setSoTimeout((int)left);
                  Socket socket = server.accept();
                  if (open.incrementAndGet() > 8) {
                     open.decrementAndGet();
                     closeQuietly(socket);
                  } else {
                     undecided.incrementAndGet();
                     AtomicBoolean decided = new AtomicBoolean();
                     Runnable decide = () -> {
                        if (decided.compareAndSet(false, true)) {
                           undecided.decrementAndGet();
                        }
                     };
                     Thread thread = new Thread(() -> {
                        try {
                           Socket twrVar0$$ = socket;

                           try {
                              this.handle(socket, server, id, verifier, state, socketTimeoutMs, claimed, winner, decide);
                           } catch (Throwable var20) {
                              if (socket != null) {
                                 try {
                                    twrVar0$$.close();
                                 } catch (Throwable var19) {
                                    var20.addSuppressed(var19);
                                 }
                              }

                              throw var20;
                           }

                           if (socket != null) {
                              socket.close();
                           }
                        } catch (IOException var21) {
                        } finally {
                           decide.run();
                           open.decrementAndGet();
                        }
                     }, "SkyLyrics Spotify sign-in connection");
                     thread.setDaemon(true);
                     thread.start();
                  }
               }
            } catch (Throwable var34) {
               if (server != null) {
                  try {
                     var38.close();
                  } catch (Throwable var33) {
                     var34.addSuppressed(var33);
                  }
               }

               throw var34;
            }
         } catch (SocketTimeoutException var35) {
            awaitUndecided(undecided);
            if (!claimed.get()) {
               this.setProblem(server, Tr.t("Sign-in timed out"));
            }
         } catch (IOException var36) {
         }

         Thread last = winner.get();
         if (last != null) {
            try {
               last.join(20000L);
            } catch (InterruptedException var32) {
               Thread.currentThread().interrupt();
            }
         }
      } finally {
         synchronized (this) {
            if (this.loginServer == server) {
               this.loginServer = null;
            }
         }
      }
   }

   private static void awaitUndecided(AtomicInteger undecided) {
      long end = System.nanoTime() + 10000000000L;

      try {
         while (undecided.get() > 0 && System.nanoTime() - end < 0L) {
            Thread.sleep(5L);
         }
      } catch (InterruptedException var4) {
         Thread.currentThread().interrupt();
      }
   }

   private void handle(
      Socket socket,
      ServerSocket server,
      String id,
      String verifier,
      String state,
      int socketTimeoutMs,
      AtomicBoolean claimed,
      AtomicReference<Thread> winner,
      Runnable decide
   ) throws IOException {
      socket.setSoTimeout(socketTimeoutMs);
      Map<String, String> query = callbackQuery(requestLine(bounded(socket.getInputStream(), System.nanoTime() + 10000000000L, System::nanoTime, ms -> {
         try {
            socket.setSoTimeout(ms);
         } catch (SocketException var3x) {
            throw new UncheckedIOException(var3x);
         }
      }, socketTimeoutMs)));
      boolean mine = query != null && state.equals(query.get("state")) && claimed.compareAndSet(false, true);
      if (mine) {
         winner.set(Thread.currentThread());
      }

      decide.run();
      if (!mine) {
         respond(socket.getOutputStream(), "404 Not Found", Tr.t("Nothing here."));
      } else {
         try {
            String code = query.get("code");
            if (code != null) {
               String message;
               try {
                  JsonObject tokens = this.token(
                     form(
                        "grant_type",
                        "authorization_code",
                        "code",
                        code,
                        "redirect_uri",
                        "http://127.0.0.1:43827/callback",
                        "client_id",
                        id,
                        "code_verifier",
                        verifier
                     )
                  );
                  boolean finished = this.finishLogin(server, id, tokens);
                  this.flush();
                  if (finished) {
                     message = Tr.t("Signed in. You can close this tab and go back to Minecraft.");
                  } else {
                     message = Tr.t("Sign-in was cancelled");
                  }
               } catch (InterruptedException | RuntimeException | IOException var19) {
                  message = Tr.t("Sign-in failed: %s", failureText(var19));
                  LOG.warn("Spotify sign-in failed: {}", LogText.chain(var19));
                  this.setProblem(server, message);
               }

               respond(socket.getOutputStream(), "200 OK", message);
               return;
            }

            String cancelled = Tr.t("Sign-in was cancelled");
            this.setProblem(server, cancelled);
            respond(socket.getOutputStream(), "200 OK", cancelled);
         } finally {
            closeQuietly(server);
         }
      }
   }

   private synchronized void setProblem(ServerSocket server, String text) {
      if (this.loginServer == server) {
         this.problem = text;
      }
   }

   private synchronized boolean finishLogin(ServerSocket server, String id, JsonObject tokens) {
      if (this.loginServer == server && id.equals(this.id())) {
         this.signInGeneration++;
         this.accept(id, tokens);
         return true;
      } else {
         return false;
      }
   }

   static String failureText(Throwable e) {
      if (MediaTracker.networkFailure(e)) {
         return Tr.t("Can't reach the internet or Spotify");
      } else if (e instanceof SpotifyWebSource.Refused r) {
         return r.appRejected ? Tr.t("Spotify no longer accepts your Client ID, check it and sign in again") : Tr.t("Something went wrong, try again");
      } else {
         String message = e.getMessage();
         return e instanceof IOException && message != null && !message.isBlank() ? message : Tr.t("Something went wrong, try again");
      }
   }

   private static void closeQuietly(Closeable c) {
      try {
         c.close();
      } catch (IOException var2) {
      }
   }

   static String requestLine(InputStream in) throws IOException {
      String first = line(in);
      int total = first.length();

      while (total < 16384) {
         String header = line(in);
         if (header.isEmpty()) {
            break;
         }

         total += header.length();
      }

      return first;
   }

   static InputStream bounded(final InputStream in, final long deadlineNs, final LongSupplier nowNs, final IntConsumer setTimeoutMs, final int perReadMs) {
      return new InputStream() {
         @Override
         public int read() throws IOException {
            long leftMs = (deadlineNs - nowNs.getAsLong()) / 1000000L;
            if (leftMs <= 0L) {
               throw new SocketTimeoutException("The request took too long");
            } else {
               try {
                  setTimeoutMs.accept((int)Math.min((long)perReadMs, leftMs));
               } catch (UncheckedIOException var4) {
                  throw var4.getCause();
               }

               return in.read();
            }
         }
      };
   }

   private static String line(InputStream in) throws IOException {
      StringBuilder line = new StringBuilder();

      int c;
      while ((c = in.read()) != -1 && c != 10 && line.length() < 8192) {
         if (c != 13) {
            line.append((char)c);
         }
      }

      return line.toString();
   }

   private static void respond(OutputStream out, String status, String message) throws IOException {
      String safe = message.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
      byte[] body = ("<!doctype html><meta charset=utf-8><title>Beli's SkyLyrics</title><body style=\"background:#14111f;color:#ece8f8;font:18px system-ui,sans-serif;display:grid;place-items:center;height:90vh\"><div style=\"text-align:center\"><div style=\"color:#b79cff;font-weight:700;margin-bottom:12px\">Beli's SkyLyrics</div><div dir=auto>"
            + safe
            + "</div></div>")
         .getBytes(StandardCharsets.UTF_8);
      out.write(
         ("HTTP/1.1 " + status + "\r\nContent-Type: text/html; charset=utf-8\r\nContent-Length: " + body.length + "\r\nConnection: close\r\n\r\n")
            .getBytes(StandardCharsets.US_ASCII)
      );
      out.write(body);
      out.flush();
   }

   @Nullable
   static Map<String, String> callbackQuery(String requestLine) {
      String[] parts = requestLine.split(" ");
      if (parts.length >= 2 && parts[0].equals("GET")) {
         String target = parts[1];
         int q = target.indexOf(63);
         if (!(q < 0 ? target : target.substring(0, q)).equals("/callback")) {
            return null;
         } else {
            Map<String, String> out = new HashMap<>();
            if (q >= 0) {
               for (String pair : target.substring(q + 1).split("&")) {
                  int eq = pair.indexOf(61);

                  try {
                     out.put(
                        URLDecoder.decode(eq < 0 ? pair : pair.substring(0, eq), StandardCharsets.UTF_8),
                        eq < 0 ? "" : URLDecoder.decode(pair.substring(eq + 1), StandardCharsets.UTF_8)
                     );
                  } catch (IllegalArgumentException var11) {
                  }
               }
            }

            return out;
         }
      } else {
         return null;
      }
   }

   static String challenge(String verifier) {
      try {
         return B64.encodeToString(MessageDigest.getInstance("SHA-256").digest(verifier.getBytes(StandardCharsets.US_ASCII)));
      } catch (NoSuchAlgorithmException var2) {
         throw new IllegalStateException(var2);
      }
   }

   static String authorizeUrl(String id, String challenge, String state) {
      return "https://accounts.spotify.com/authorize?"
         + form(
            "client_id",
            id,
            "response_type",
            "code",
            "redirect_uri",
            "http://127.0.0.1:43827/callback",
            "code_challenge_method",
            "S256",
            "code_challenge",
            challenge,
            "scope",
            "user-read-currently-playing user-read-playback-state user-modify-playback-state user-library-read playlist-read-private playlist-read-collaborative",
            "state",
            state
         );
   }

   static String form(String... keysAndValues) {
      StringBuilder sb = new StringBuilder();

      for (int i = 0; i + 1 < keysAndValues.length; i += 2) {
         if (!sb.isEmpty()) {
            sb.append('&');
         }

         sb.append(URLEncoder.encode(keysAndValues[i], StandardCharsets.UTF_8))
            .append('=')
            .append(URLEncoder.encode(keysAndValues[i + 1], StandardCharsets.UTF_8));
      }

      return sb.toString();
   }

   private JsonObject token(String body) throws IOException, InterruptedException {
      HttpRequest request = HttpRequest.newBuilder(URI.create("https://accounts.spotify.com/api/token"))
         .timeout(Duration.ofSeconds(10L))
         .header("User-Agent", "BelisSkyLyrics (https://github.com/arbelonson-source/belis-skylyrics)")
         .header("Content-Type", "application/x-www-form-urlencoded")
         .POST(BodyPublishers.ofString(body))
         .build();
      HttpResponse<String> response = this.send(request);
      JsonObject json = object(response.body());
      if (response.statusCode() == 429) {
         this.holdOff(response);
      }

      String error = json != null && response.statusCode() == 400 ? string(json, "error") : null;
      if ("invalid_grant".equals(error)) {
         throw new SpotifyWebSource.Refused(string(json, "error_description"), false);
      } else if (!"invalid_client".equals(error) && !"unauthorized_client".equals(error)) {
         if (response.statusCode() == 200 && json != null && string(json, "access_token") != null) {
            if (tokenSeconds(json) < 0L) {
               throw new SpotifyWebSource.Unreadable("Spotify's token answer has an expires_in that isn't a number");
            } else if (!sendable(string(json, "access_token"))) {
               throw new SpotifyWebSource.Unreadable("Spotify's token answer has an access token no request header can carry");
            } else {
               return json;
            }
         } else {
            String why = json == null ? null : string(json, "error_description");
            throw new IOException(answerText(response.statusCode()), new IOException("HTTP " + response.statusCode() + (why != null ? ": " + why : "")));
         }
      } else {
         throw new SpotifyWebSource.Refused(string(json, "error_description"), true);
      }
   }

   static boolean sendable(String token) {
      return !token.isEmpty() && token.chars().allMatch(c -> c > 32 && c < 127);
   }

   static String answerText(int status) {
      return status == 429
         ? Tr.t("Spotify is getting too many requests, wait a moment")
         : (status >= 500 ? Tr.t("Spotify is having problems right now") : Tr.t("Spotify didn't answer, try again"));
   }

   private synchronized void accept(String id, JsonObject json) {
      this.accessToken = string(json, "access_token");
      this.accessUntilNs = System.nanoTime() + tokenSeconds(json) * 1000000000L - 60000000000L;
      String refresh = string(json, "refresh_token");
      String scope = string(json, "scope");
      boolean changed = scope != null && !scope.equals(this.grantedScopes);
      if (changed) {
         this.grantedScopes = scope;
      }

      if (refresh != null && (!refresh.equals(this.refreshToken) || !id.equals(this.tokenClient))) {
         this.refreshToken = refresh;
         this.tokenClient = id;
         changed = true;
      }

      if (changed && this.refreshToken != null) {
         this.pendingWrite = new SpotifyWebSource.Write(this.snapshotJson());
      }

      this.problem = "";
      this.pollNow = true;
   }

   static long tokenSeconds(JsonObject json) {
      JsonElement e = json.get("expires_in");
      if (e == null || e.isJsonNull()) {
         return 3600L;
      } else if (e.isJsonPrimitive() && !e.getAsJsonPrimitive().isBoolean()) {
         double seconds;
         try {
            seconds = e.getAsDouble();
         } catch (NumberFormatException var5) {
            return -1L;
         }

         return Double.isNaN(seconds) ? -1L : (long)Math.max(0.0, Math.min(seconds, 86400.0));
      } else {
         return -1L;
      }
   }

   static boolean keepRefresh(long started, long current) {
      return started == current;
   }

   private String access() throws IOException, InterruptedException {
      synchronized (this.refreshLock) {
         String id = this.id();
         String refresh;
         long started;
         synchronized (this) {
            refresh = this.refreshToken;
            if (refresh == null || !id.equals(this.tokenClient)) {
               throw notSetUp(id);
            }

            if (this.accessToken != null && System.nanoTime() < this.accessUntilNs) {
               return this.accessToken;
            }

            started = this.signInGeneration;
         }

         JsonObject result = null;
         boolean refused = false;
         boolean appRejected = false;
         String[] adopted = null;

         try {
            result = this.token(form("grant_type", "refresh_token", "refresh_token", refresh, "client_id", id));
         } catch (SpotifyWebSource.Refused var24) {
            if (var24.appRejected) {
               refused = true;
               appRejected = true;
            } else {
               adopted = this.waitForOtherLogin(id, refresh);
               if (adopted == null) {
                  refused = true;
               } else {
                  try {
                     result = this.token(form("grant_type", "refresh_token", "refresh_token", adopted[0], "client_id", id));
                  } catch (SpotifyWebSource.Refused var21) {
                     refused = true;
                     appRejected = var21.appRejected;
                  }
               }
            }
         }

         String e2;
         try {
            synchronized (this) {
               if (!keepRefresh(started, this.signInGeneration)) {
                  throw notSetUp(id);
               }

               if (refused) {
                  this.signOutInMemory();
                  this.problem = appRejected
                     ? Tr.t("Spotify no longer accepts your Client ID, check it and sign in again")
                     : Tr.t("Spotify signed you out, sign in again");
                  throw new IOException(this.problem);
               }

               if (adopted != null) {
                  this.refreshToken = adopted[0];
                  this.tokenClient = id;
                  this.grantedScopes = adopted[1];
               }

               this.accept(id, result);
               e2 = this.accessToken;
            }
         } finally {
            this.flush();
         }

         return e2;
      }
   }

   @Nullable
   private String[] waitForOtherLogin(String id, String used) throws InterruptedException {
      String[] found = this.otherLogin(id, used);

      for (int i = 0; found == null && i < this.otherLoginWaitsMs.length; i++) {
         this.sleeper.sleep(this.otherLoginWaitsMs[i]);
         found = this.otherLogin(id, used);
      }

      return found;
   }

   @Nullable
   private String[] otherLogin(String id, String used) {
      try {
         if (Files.isRegularFile(this.loginFile)) {
            JsonObject json = object(Files.readString(this.loginFile, StandardCharsets.UTF_8));
            String saved = json == null ? null : string(json, "refreshToken");
            if (saved != null && !saved.equals(used) && id.equals(string(json, "clientId"))) {
               return new String[]{saved, orEmpty(string(json, "scopes"))};
            }
         }
      } catch (IOException var5) {
         LOG.warn("Couldn't read the Spotify sign-in: {}", LogText.of(var5));
      }

      return null;
   }

   private void load() {
      Leftovers.cleanTempsOf(this.loginFile, System.currentTimeMillis());

      try {
         if (Files.exists(this.loginFile)) {
            if (!Files.isRegularFile(this.loginFile)) {
               LOG.warn("The Spotify sign-in {} isn't a plain file, so you are signed out.", this.loginFile.getFileName());
               return;
            }

            PrivateFile.closeToOthers(this.loginFile);
            if (SafeFile.tooBig(this.loginFile)) {
               this.damagedLogin("it is far too big to be ours");
               return;
            }

            String text = SafeFile.readText(this.loginFile, this.loginReader, 3, 150L);
            JsonObject json = object(text);
            if (json != null) {
               this.refreshToken = string(json, "refreshToken");
               String client = string(json, "clientId");
               this.tokenClient = client == null ? "" : client;
               this.grantedScopes = orEmpty(string(json, "scopes"));
            } else if (!text.isBlank()) {
               this.damagedLogin("it isn't valid sign-in JSON");
            }
         }
      } catch (CharacterCodingException var4) {
         this.damagedLogin("it isn't valid text");
      } catch (IOException var5) {
         LOG.warn("Couldn't read the Spotify sign-in: {}", LogText.of(var5));
      }
   }

   private void damagedLogin(String why) {
      LOG.warn("The Spotify sign-in file is damaged ({}), so you are signed out (kept a copy as {}.bad).", LogText.scrub(why), this.loginFile.getFileName());

      try {
         Path copy = SafeFile.keepBad(this.loginFile);
         if (Files.getFileAttributeView(copy, PosixFileAttributeView.class) == null) {
            PrivateFile.restrictToOwner(copy);
         } else {
            PrivateFile.closeToOthers(copy);
         }
      } catch (RuntimeException | IOException var3) {
         LOG.warn("Couldn't keep a copy of the damaged Spotify sign-in file: {}", LogText.of(var3));
      }
   }

   private String snapshotJson() {
      JsonObject json = new JsonObject();
      json.addProperty("clientId", this.tokenClient);
      json.addProperty("refreshToken", this.refreshToken);
      json.addProperty("scopes", this.grantedScopes);
      return json.toString();
   }

   void acceptAndSave(String id, JsonObject json) {
      synchronized (this) {
         this.accept(id, json);
      }

      this.flush();
   }

   private void flush() {
      while (this.writing.compareAndSet(false, true)) {
         try {
            SpotifyWebSource.Write w;
            synchronized (this) {
               w = this.pendingWrite;
               this.pendingWrite = null;
            }

            if (w != null) {
               this.beforeSave.run();
               if (w.json() == null) {
                  try {
                     SafeFile.remove(this.loginFile, this.remover, 6, 25L);
                  } catch (IOException var11) {
                     LOG.warn("Couldn't remove the Spotify sign-in: {}", LogText.of(var11));
                  }
               } else {
                  this.writeFile(w.json());
               }
            }
         } finally {
            this.writing.set(false);
         }

         synchronized (this) {
            if (this.pendingWrite == null) {
               return;
            }
         }
      }
   }

   private void writeFile(String text) {
      try {
         Files.createDirectories(this.loginFile.getParent());
         Path target = SafeFile.writeTarget(this.loginFile);
         Path tmp = Files.createTempFile(target.getParent(), this.loginFile.getFileName() + ".", ".tmp");
         boolean done = false;

         try {
            if (Files.getFileAttributeView(tmp, PosixFileAttributeView.class) == null) {
               PrivateFile.restrictToOwner(tmp);
            }

            SafeFile.writeDurably(tmp, text, this.forceSaves);
            SafeFile.replace(tmp, target);
            done = true;
         } finally {
            if (!done) {
               try {
                  Files.deleteIfExists(tmp);
               } catch (IOException var12) {
               }
            }
         }
      } catch (IOException var14) {
         LOG.warn("Couldn't save the Spotify sign-in: {}", LogText.of(var14));
      }
   }

   void holdOff(@Nullable String retryAfter) {
      long until = System.nanoTime() + SpotifyPace.retryAfterNs(retryAfter);
      synchronized (this.holdLock) {
         if (until - this.holdUntilNs > 0L) {
            this.holdUntilNs = until;
         }
      }
   }

   private void holdOff(HttpResponse<?> response) {
      this.holdOff(response.headers().firstValue("Retry-After").orElse(null));
   }

   void pressTaken() {
      this.pressedAt = System.nanoTime();
      this.afterPress = 3;
      this.pollNow = true;
   }

   void settle(long now) {
      this.pollNow = false;
      this.askedNs = now;
      this.askedWith = this.id();
   }

   boolean pollDue(long now, boolean looking) {
      if (now - this.holdUntilNs < 0L) {
         return false;
      } else if (this.pollNow) {
         return true;
      } else {
         boolean busy = this.last.playing() || this.unnamedPlays || this.recheck > 0 || this.afterPress > 0;
         long wait = this.failures > 0 ? this.failDelayNs : SpotifyPace.intervalNs(busy, looking);
         return now - this.askedNs >= wait;
      }
   }

   static boolean ownerNeedsPremium(@Nullable String body) {
      JsonObject json = object(body);
      JsonObject error = json == null ? null : child(json, "error");
      String message = error == null ? null : string(error, "message");
      return message != null && message.toLowerCase(Locale.ROOT).contains("premium");
   }

   static String forbiddenText(@Nullable String body) {
      return ownerNeedsPremium(body)
         ? Tr.t("Spotify needs Premium on the account that created your Spotify app")
         : Tr.t("Spotify blocked this app. On the Spotify dashboard, add your account under User Management");
   }

   @Override
   public Snapshot poll() throws Exception {
      long now = System.nanoTime();
      if (!this.id().equals(this.askedWith)) {
         this.pollNow = true;
      }

      if (!this.pollDue(now, this.looking.getAsBoolean())) {
         return this.last;
      } else {
         this.settle(now);

         try {
            Snapshot result = this.ask();
            this.failures = 0;
            this.lastFailure = null;
            return result;
         } catch (IOException var5) {
            this.failures++;
            this.lastFailure = var5;
            this.failDelayNs = SpotifyPace.failureDelayNs(var5 instanceof SpotifyWebSource.BadStatus b ? b.status : 0, this.failures);
            if (var5 instanceof SpotifyWebSource.BadStatus bx && bx.status == 401) {
               this.pollNow = false;
            }

            throw var5;
         }
      }
   }

   @Nullable
   @Override
   public Throwable failing() {
      return this.lastFailure;
   }

   private Snapshot ask() throws IOException, InterruptedException {
      long generation = this.signInGeneration();
      String token = this.access();
      long sent = System.nanoTime();
      Snapshot before = this.last;
      HttpResponse<String> response = this.api("GET", "/me/player/currently-playing?additional_types=episode", token);
      if (response.statusCode() == 401) {
         this.refused(token);
         String renewed = this.access();
         sent = System.nanoTime();
         response = this.api("GET", "/me/player/currently-playing?additional_types=episode", renewed);
      }

      long readAt = sent + (System.nanoTime() - sent) / 2L;
      switch (response.statusCode()) {
         case 200:
         case 204:
            synchronized (this) {
               if (!keepRefresh(generation, this.signInGeneration)) {
                  return Snapshot.NOTHING;
               }

               this.last = response.statusCode() == 200 ? this.staleGuard.apply(this.last, parse(response.body(), readAt)) : Snapshot.NOTHING;
               this.unnamedPlays = response.statusCode() == 200 && this.last.track().isNone() && saysPlaying(object(response.body()));
            }

            if (this.afterPress > 0 && sent - this.pressedAt >= 0L) {
               this.afterPress--;
            }

            if (!this.last.track().isNone()) {
               this.recheck = 0;
            } else if (!before.track().isNone()) {
               this.recheck = 3;
            } else if (this.recheck > 0) {
               this.recheck--;
            }

            return this.last;
         case 429:
            this.holdOff(response);
            return this.last;
         default:
            throw new SpotifyWebSource.BadStatus(response.statusCode(), response.body());
      }
   }

   private HttpResponse<String> api(String method, String path, String token) throws IOException, InterruptedException {
      return this.api(method, path, token, null);
   }

   private synchronized void refused(String token) {
      if (token.equals(this.accessToken)) {
         this.accessToken = null;
      }
   }

   private HttpResponse<String> api(String method, String path, String token, @Nullable String json) throws IOException, InterruptedException {
      Builder request = HttpRequest.newBuilder(URI.create("https://api.spotify.com/v1" + path))
         .timeout(Duration.ofSeconds(8L))
         .header("User-Agent", "BelisSkyLyrics (https://github.com/arbelonson-source/belis-skylyrics)")
         .header("Authorization", "Bearer " + token);
      if (json == null) {
         request.method(method, BodyPublishers.noBody());
      } else {
         request.header("Content-Type", "application/json").method(method, BodyPublishers.ofString(json));
      }

      return this.send(request.build());
   }

   private HttpResponse<String> send(HttpRequest request) throws IOException, InterruptedException {
      try {
         return this.http().send(request, Net.bodyWithin(Net.bodyAtMost(BodyHandlers.ofString(), 4194304L), this.bodyLimit));
      } catch (IOException var3) {
         throw new SpotifyWebSource.Unreachable(var3);
      }
   }

   HttpResponse<String> call(String method, String path, @Nullable String json) throws IOException, InterruptedException {
      String token = this.access();
      HttpResponse<String> response = this.api(method, path, token, json);
      if (response.statusCode() == 401) {
         this.refused(token);
         response = this.api(method, path, this.access(), json);
      }

      if (response.statusCode() == 429) {
         this.holdOff(response);
      }

      return response;
   }

   static Snapshot parse(String body, long readAtNanos) {
      JsonObject json = object(body);
      JsonObject item = json == null ? null : child(json, "item");
      String type = json == null ? null : string(json, "currently_playing_type");
      if (item != null && !"ad".equals(type) && !"unknown".equals(type)) {
         String title = orEmpty(string(item, "name"));
         JsonObject show = child(item, "show");
         String artist;
         String album;
         JsonArray images;
         if (show != null) {
            artist = orEmpty(string(show, "publisher"));
            album = orEmpty(string(show, "name"));
            images = item.has("images") && item.get("images").isJsonArray() ? item.getAsJsonArray("images") : array(show, "images");
         } else {
            List<String> names = new ArrayList<>();
            JsonArray artists = array(item, "artists");
            if (artists != null) {
               for (JsonElement a : artists) {
                  if (a.isJsonObject() && string(a.getAsJsonObject(), "name") != null) {
                     names.add(string(a.getAsJsonObject(), "name"));
                  }
               }
            }

            artist = String.join(", ", names);
            JsonObject albumJson = child(item, "album");
            album = albumJson == null ? "" : orEmpty(string(albumJson, "name"));
            images = albumJson == null ? null : array(albumJson, "images");
         }

         long length = number(item, "duration_ms");
         long position = Math.max(0L, Math.min(number(json, "progress_ms"), length > 0L ? length : Long.MAX_VALUE));
         boolean playing = saysPlaying(json);
         Track track = TitleCleaner.clean(new Track(title, artist, album, length, bestImage(images), "Spotify", orEmpty(string(item, "uri"))));
         return new Snapshot(track, position, playing, readAtNanos);
      } else {
         return Snapshot.NOTHING;
      }
   }

   static boolean saysPlaying(@Nullable JsonObject json) {
      return json != null && json.get("is_playing") instanceof JsonPrimitive p && p.isBoolean() && p.getAsBoolean();
   }

   static String bestImage(@Nullable JsonArray images) {
      String best = "";
      long bestDiff = Long.MAX_VALUE;
      if (images != null) {
         for (JsonElement e : images) {
            if (e.isJsonObject() && string(e.getAsJsonObject(), "url") != null) {
               long w = number(e.getAsJsonObject(), "width");
               long diff = w <= 0L ? 1000L : Math.abs(w - 300L);
               if (diff < bestDiff) {
                  bestDiff = diff;
                  best = string(e.getAsJsonObject(), "url");
               }
            }
         }
      }

      return best;
   }

   @Nullable
   static JsonObject object(@Nullable String text) {
      try {
         JsonElement e = text != null && !text.isBlank() ? JsonParser.parseString(text) : null;
         return e != null && e.isJsonObject() ? e.getAsJsonObject() : null;
      } catch (RuntimeException var2) {
         return null;
      }
   }

   @Nullable
   static JsonObject child(JsonObject o, String key) {
      JsonElement e = o.get(key);
      return e != null && e.isJsonObject() ? e.getAsJsonObject() : null;
   }

   @Nullable
   static JsonArray array(JsonObject o, String key) {
      JsonElement e = o.get(key);
      return e != null && e.isJsonArray() ? e.getAsJsonArray() : null;
   }

   @Nullable
   static String string(JsonObject o, String key) {
      JsonElement e = o.get(key);
      return e != null && e.isJsonPrimitive() ? e.getAsString() : null;
   }

   static long number(JsonObject o, String key) {
      JsonElement e = o.get(key);
      if (e != null && e.isJsonPrimitive() && e.getAsJsonPrimitive().isNumber()) {
         double d = e.getAsDouble();
         return Double.isFinite(d) && Math.abs(d) <= 9.007199E15F ? (long)d : 0L;
      } else {
         return 0L;
      }
   }

   static String orEmpty(@Nullable String s) {
      return s == null ? "" : s;
   }

   @Nullable
   private String idleDevice() throws IOException, InterruptedException {
      HttpResponse<String> devices = this.call("GET", "/me/player/devices", null);
      return devices.statusCode() == 200 ? SpotifyLibrary.firstDevice(devices.body()) : null;
   }

   private void control(String method, String path) {
      try {
         HttpResponse<String> response = this.call(method, path, null);
         if (response.statusCode() == 404 && path.equals("/me/player/play")) {
            String device = this.idleDevice();
            if (device != null) {
               response = this.call(method, "/me/player/play?device_id=" + SpotifyLibrary.encode(device), null);
            }
         }

         if (response.statusCode() >= 300) {
            LOG.debug("Spotify control {} answered {}", LogText.scrub(path), response.statusCode());
         } else {
            this.pressTaken();
         }
      } catch (IOException var5) {
         LOG.debug("Spotify control failed: {}", LogText.chain(var5));
      } catch (InterruptedException var6) {
         Thread.currentThread().interrupt();
      }

      this.pollNow = true;
   }

   @Override
   public void playPause() {
      this.control("PUT", this.playingNow() ? "/me/player/pause" : "/me/player/play");
   }

   private boolean playingNow() {
      long now = System.nanoTime();
      if (now - this.askedNs > 1000000000L && now - this.holdUntilNs >= 0L && this.failures == 0) {
         this.settle(now);

         try {
            this.ask();
         } catch (IOException var4) {
            LOG.debug("Spotify play state check failed: {}", LogText.chain(var4));
         } catch (InterruptedException var5) {
            Thread.currentThread().interrupt();
         }
      }

      return this.last.playing() || this.unnamedPlays;
   }

   @Override
   public void next() {
      this.control("POST", "/me/player/next");
   }

   @Override
   public void previous() {
      this.control("POST", "/me/player/previous");
   }

   @Override
   public void seek(long positionMs) {
      this.control("PUT", "/me/player/seek?position_ms=" + Math.max(0L, positionMs));
   }

   @Override
   public String displayName() {
      return "Spotify";
   }

   @Override
   public void close() {
      this.pollNow = true;
   }

   public static enum Account {
      NO_CLIENT_ID,
      SIGNED_OUT,
      WAITING,
      SIGNED_IN;
   }

   private static final class BadStatus extends IOException {
      final int status;

      BadStatus(int status, @Nullable String body) {
         super(
            status == 403
               ? SpotifyWebSource.forbiddenText(body)
               : (
                  status == 401
                     ? Tr.t("Spotify signed you out, sign in again")
                     : (status >= 500 ? Tr.t("Spotify is having problems right now") : Tr.t("Spotify answered with error %s", status))
               )
         );
         this.status = status;
      }
   }

   static final class NotSetUp extends IOException {
      NotSetUp(String message) {
         super(message);
      }
   }

   private static final class Refused extends IOException {
      final boolean appRejected;

      Refused(String message, boolean appRejected) {
         super(message);
         this.appRejected = appRejected;
      }
   }

   @FunctionalInterface
   interface Sleeper {
      void sleep(long var1) throws InterruptedException;
   }

   static final class StaleGuard {
      static final long WINDOW_NS = 1500000000L;
      static final long MAX_BEHIND_MS = 2000L;
      private long flipAt;
      private boolean used;

      Snapshot apply(Snapshot before, Snapshot reading) {
         if (!before.track().isNone() && !reading.track().isNone() && before.track().equals(reading.track())) {
            if (reading.playing() != before.playing()) {
               this.flipAt = reading.readAtNanos();
               this.used = false;
            }

            if (this.flipAt != 0L && !this.used && reading.readAtNanos() - this.flipAt <= 1500000000L) {
               boolean ranOn = before.playing() && reading.playing();
               long expected = before.positionMs() + (ranOn ? (reading.readAtNanos() - before.readAtNanos()) / 1000000L : 0L);
               long length = reading.track().lengthMs();
               if (length > 0L) {
                  expected = Math.min(expected, length);
               }

               long behind = expected - reading.positionMs();
               if (behind > 0L && behind < 2000L) {
                  this.used = true;
                  return new Snapshot(reading.track(), expected, reading.playing(), reading.readAtNanos(), reading.rate());
               } else {
                  return reading;
               }
            } else {
               return reading;
            }
         } else {
            this.flipAt = 0L;
            return reading;
         }
      }
   }

   static final class Unreachable extends IOException {
      Unreachable(IOException cause) {
         super(Tr.t("Can't reach the internet or Spotify"), cause);
      }
   }

   static final class Unreadable extends IOException {
      Unreadable(String detail) {
         super(null, new IOException(detail));
      }
   }

   private static record Write(@Nullable String json) {
   }
}
