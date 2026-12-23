package dev.beli.skylyrics.gui;

import java.util.ArrayList;
import java.util.List;

record IntroPage(String heading, List<String> paragraphs, List<String> keys, String chosen) {
   String spoken() {
      return this.spokenOn("", "");
   }

   String spokenOn(String screen, String place) {
      List<String> parts = new ArrayList<>();
      parts.add(screen);
      parts.add(this.heading);
      parts.add(place);
      parts.addAll(this.paragraphs);
      parts.addAll(this.keys);
      return Narration.join(parts.toArray(new String[0]));
   }
}
