package dev.beli.skylyrics.media;

public record LibraryItem(String id, String uri, String title, String artists, String album, String coverUrl, long lengthMs, String context) {
}
