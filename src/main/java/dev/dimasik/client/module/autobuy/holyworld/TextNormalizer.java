package dev.dimasik.client.module.autobuy.holyworld;

import java.text.Normalizer;
import java.text.Normalizer.Form;
import java.util.Locale;
import java.util.regex.Pattern;

public final class TextNormalizer {
   private static final Pattern NON_WORD = Pattern.compile("[^\\p{L}\\p{N}\\s]");
   private static final Pattern WHITESPACE = Pattern.compile("\\s+");

   private TextNormalizer() {
   }

   public static String normalize(String s) {
      if (s == null) {
         return "";
      } else {
         String r = Normalizer.normalize(s.replaceAll("(?i)§[0-9A-FK-ORX]", "").replaceAll("\\p{Cf}", ""), Form.NFKC);
         r = mapSmallCaps(r);
         r = r.toLowerCase(Locale.ROOT).replace('ё', 'е');
         r = NON_WORD.matcher(r).replaceAll(" ");
         return WHITESPACE.matcher(r).replaceAll(" ").trim();
      }
   }

   private static String mapSmallCaps(String s) {
      StringBuilder b = new StringBuilder(s.length());

      for (int i = 0; i < s.length(); i++) {
         b.append(mapChar(s.charAt(i)));
      }

      return b.toString();
   }

   private static char mapChar(char c) {
      return switch (c) {
         case 'ǫ' -> 'Q';
         case 'ɢ' -> 'G';
         case 'ɪ' -> 'I';
         case 'ɴ' -> 'N';
         case 'ʀ' -> 'R';
         case 'ʏ' -> 'Y';
         case 'ʙ' -> 'B';
         case 'ʜ' -> 'H';
         case 'ʟ' -> 'L';
         case 'ғ' -> 'F';
         case 'ᴀ' -> 'A';
         case 'ᴄ' -> 'C';
         case 'ᴅ' -> 'D';
         case 'ᴇ' -> 'E';
         case 'ᴊ' -> 'J';
         case 'ᴋ' -> 'K';
         case 'ᴍ' -> 'M';
         case 'ᴏ' -> 'O';
         case 'ᴘ' -> 'P';
         case 'ᴛ' -> 'T';
         case 'ᴜ' -> 'U';
         case 'ᴠ' -> 'V';
         case 'ᴡ' -> 'W';
         case 'ᴢ' -> 'Z';
         case 'ꜰ' -> 'F';
         case 'ꜱ' -> 'S';
         default -> c;
      };
   }

   public static boolean nameMatches(String expected, String actual) {
      if (expected == null || expected.isBlank()) {
         return true;
      } else if (actual == null) {
         return false;
      } else {
         String e = normalize(expected);
         String a = normalize(actual);
         return !e.isEmpty() && !a.isEmpty() ? e.equals(a) || wholeWord(a, e) || wholeWord(e, a) : true;
      }
   }

   public static boolean keywordIn(String haystack, String needle) {
      if (needle == null || needle.isBlank()) {
         return true;
      } else if (haystack == null) {
         return false;
      } else {
         String h = normalize(haystack);
         String n = normalize(needle);
         return n.isEmpty() || wholeWord(h, n);
      }
   }

   private static boolean wholeWord(String text, String sub) {
      if (text.equals(sub)) {
         return true;
      } else {
         int from = 0;

         while (true) {
            int idx = text.indexOf(sub, from);
            if (idx < 0) {
               return false;
            }

            boolean leftOk = idx == 0 || text.charAt(idx - 1) == ' ';
            int end = idx + sub.length();
            boolean rightOk = end == text.length() || text.charAt(end) == ' ';
            if (leftOk && rightOk) {
               return true;
            }

            from = idx + 1;
         }
      }
   }
}

