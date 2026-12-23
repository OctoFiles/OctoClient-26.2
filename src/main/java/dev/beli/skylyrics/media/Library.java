package dev.beli.skylyrics.media;

import java.util.List;
import java.util.concurrent.CompletableFuture;

public interface Library {
   CompletableFuture<SpotifyLibrary.Page<LibraryItem>> search(String var1, int var2);

   CompletableFuture<SpotifyLibrary.Page<LibraryItem>> liked(int var1);

   CompletableFuture<SpotifyLibrary.Page<LibraryPlaylist>> playlists(int var1);

   CompletableFuture<SpotifyLibrary.Page<LibraryItem>> playlist(LibraryPlaylist var1, int var2);

   CompletableFuture<String> play(LibraryItem var1, List<LibraryItem> var2);

   CompletableFuture<String> playPlaylist(LibraryPlaylist var1);
}
