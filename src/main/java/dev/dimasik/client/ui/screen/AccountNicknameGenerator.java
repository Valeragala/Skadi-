package dev.dimasik.client.ui.screen;

import java.util.ArrayDeque;
import java.util.Collection;
import java.util.Deque;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;
import java.util.regex.Pattern;

final class AccountNicknameGenerator {
   private static final String[] MODIFIERS = {
         "Amber", "Arctic", "Astral", "Brisk", "Bronze", "Calm", "Cinder", "Clover",
         "Cobalt", "Coral", "Cosmic", "Cotton", "Crimson", "Dapper", "Dusty", "Ember",
         "Fable", "Faded", "Fern", "Flint", "Foggy", "Frost", "Golden", "Hazy",
         "Honey", "Hushed", "Indigo", "Ivory", "Jade", "Lemon", "Lilac", "Lunar",
         "Maple", "Mellow", "Mint", "Misty", "Mossy", "Neon", "Nimble", "Ochre",
         "Olive", "Opal", "Orchid", "Paper", "Peach", "Plum", "Polar", "Quiet",
         "Rapid", "Reed", "River", "Rosy", "Rustic", "Sable", "Silver", "Slate",
         "Solar", "Storm", "Sunny", "Swift", "Teal", "Urban", "Velvet", "Vivid",
         "Wicker", "Wild", "Winter", "Woven"
   };
   private static final String[] WORDS = {
         "Anchor", "Badger", "Beacon", "Birch", "Bison", "Blossom", "Breeze", "Brook",
         "Cactus", "Caper", "Cedar", "Chisel", "Circuit", "Comet", "Cricket", "Dahlia",
         "Drift", "Echo", "Finch", "Fjord", "Flare", "Flask", "Garnet", "Gecko",
         "Glider", "Grove", "Harbor", "Heron", "Hollow", "Jigsaw", "Juniper", "Kestrel",
         "Kettle", "Lagoon", "Lantern", "Lichen", "Loom", "Mantis", "Marble", "Meadow",
         "Meteor", "Mochi", "Moth", "Muffin", "Nimbus", "Oasis", "Otter", "Pebble",
         "Petal", "Pigeon", "Plover", "Pocket", "Poppy", "Puddle", "Quartz", "Quill",
         "Raven", "Ridge", "Sailor", "Shell", "Sparrow", "Sprout", "Thistle", "Toffee",
         "Tundra", "Turnip", "Vault", "Walnut", "Willow", "Wren", "Yarrow", "Zephyr"
   };
   private static final String[] SHORT_STARTS = {
         "ba", "bru", "da", "de", "dru", "fe", "fi", "go", "gru", "ha", "ja", "jo",
         "ka", "ke", "ki", "ko", "la", "lo", "lu", "ma", "me", "mi", "mo", "mu",
         "na", "ne", "ni", "no", "nu", "pa", "pi", "po", "pra", "ra", "re", "ri",
         "ro", "sa", "se", "shu", "so", "ta", "te", "ti", "to", "tra", "va", "ve",
         "vu", "wo", "ya", "za", "ze", "zo"
   };
   private static final String[] SHORT_ENDS = {
         "bex", "bin", "bun", "chi", "dek", "den", "dix", "fen", "fin", "fiz",
         "glo", "jex", "kai", "kin", "ko", "kyo", "lan", "lek", "lix", "lo",
         "lun", "mek", "mir", "mok", "mox", "nak", "nek", "nix", "no", "nor",
         "paz", "pin", "rin", "riz", "rok", "ron", "ru", "sha", "tan", "tek",
         "tin", "to", "tov", "ven", "vex", "vin", "vox", "wan", "wen", "yze",
         "zai", "zen", "zil", "zlo", "zun"
   };
   private static final String[] FANTASY_STARTS = {
         "Adra", "Aela", "Arve", "Asha", "Auri", "Brea", "Cale", "Cora", "Dae",
         "Dima", "Eira", "Eli", "Enya", "Fara", "Fio", "Gala", "Hale", "Ilya",
         "Iona", "Jera", "Kaia", "Kora", "Kyra", "Lira", "Lua", "Mae", "Mira",
         "Nae", "Nera", "Niva", "Olea", "Ori", "Phae", "Qira", "Rhea", "Riva",
         "Rune", "Sera", "Sio", "Sylva", "Tala", "Tero", "Thea", "Thia", "Una",
         "Ura", "Vala", "Vae", "Vira", "Wyla", "Xela", "Ylva", "Zae", "Zyva"
   };
   private static final String[] FANTASY_ENDS = {
         "dalis", "dara", "dell", "dren", "fenn", "gath", "glen", "keth", "kiri",
         "kora", "lance", "lark", "len", "less", "lia", "lith", "lune", "mara",
         "mere", "mira", "nali", "nara", "neth", "nora", "rane", "rel", "reth",
         "riel", "rion", "ryn", "sari", "selle", "shel", "sira", "sol", "tali",
         "tane", "thiel", "thra", "tov", "vale", "vana", "vane", "varis", "vel",
         "veth", "vyn", "wyn", "xari", "yriel", "zair", "zel", "zora"
   };
   private static final int MAX_ATTEMPTS = 48;
   private static final int PREFERRED_STYLE_ATTEMPTS = 16;
   private static final int RECENT_NAME_LIMIT = 48;
   private static final Pattern NON_LETTERS = Pattern.compile("[^a-z]");
   private static final Style[] STYLES = Style.values();

   private final Set<String> generatedNames = new HashSet<>();
   private final Deque<String> recentStems = new ArrayDeque<>();
   private Style lastStyle;

   String generate(Collection<String> usedNames) {
      Set<String> usedKeys = new HashSet<>();
      Set<String> comparedStems = new HashSet<>(this.recentStems);
      for (String usedName : usedNames) {
         String key = usedName.toLowerCase(Locale.ROOT);
         usedKeys.add(key);
         String stem = stem(key);
         if (!stem.isEmpty()) {
            comparedStems.add(stem);
         }
      }

      ThreadLocalRandom random = ThreadLocalRandom.current();
      Style preferredStyle = this.chooseStyle(random);
      Style bestStyle = preferredStyle;
      String bestName = null;
      int bestPenalty = Integer.MAX_VALUE;
      for (int attempt = 0; attempt < MAX_ATTEMPTS; attempt++) {
         Style style = attempt < PREFERRED_STYLE_ATTEMPTS ? preferredStyle : this.chooseStyle(random);
         String name = createName(style, random);
         String key = name.toLowerCase(Locale.ROOT);
         if (usedKeys.contains(key) || this.generatedNames.contains(key)) {
            continue;
         }

         String stem = stem(key);
         int penalty = comparedStems.contains(stem) ? 4 : 0;
         int[] editRow = new int[stem.length() + 1];
         for (String other : comparedStems) {
            if (similar(stem, other, editRow)) {
               penalty++;
               if (penalty >= bestPenalty) {
                  break;
               }
            }
         }
         if (penalty < bestPenalty) {
            bestName = name;
            bestStyle = style;
            bestPenalty = penalty;
            if (penalty == 0) {
               break;
            }
         }
      }

      // Keep the button usable even if every sampled name was already used.
      if (bestName == null) {
         bestName = unusedNumberedName(random, usedKeys);
         bestStyle = Style.NUMBERED;
      }
      String key = bestName.toLowerCase(Locale.ROOT);
      this.generatedNames.add(key);
      if (this.recentStems.size() == RECENT_NAME_LIMIT) {
         this.recentStems.removeFirst();
      }
      this.recentStems.addLast(stem(key));
      this.lastStyle = bestStyle;
      return bestName;
   }

   private Style chooseStyle(ThreadLocalRandom random) {
      if (this.lastStyle == null) {
         return STYLES[random.nextInt(STYLES.length)];
      }
      int index = random.nextInt(STYLES.length - 1);
      return STYLES[index < this.lastStyle.ordinal() ? index : index + 1];
   }

   private static String createName(Style style, ThreadLocalRandom random) {
      return switch (style) {
         case SHORT -> {
            String name = pick(SHORT_STARTS, random) + pick(SHORT_ENDS, random);
            yield random.nextBoolean() ? name : Character.toUpperCase(name.charAt(0)) + name.substring(1);
         }
         case FANTASY -> pick(FANTASY_STARTS, random) + pick(FANTASY_ENDS, random);
         case COMPOUND -> pick(MODIFIERS, random) + pick(WORDS, random);
         case UNDERSCORE -> (pick(MODIFIERS, random) + "_" + pick(WORDS, random)).toLowerCase(Locale.ROOT);
         case NUMBERED -> {
            String word = pick(WORDS, random);
            if (random.nextBoolean()) {
               word = word.toLowerCase(Locale.ROOT);
            }
            int number = switch (random.nextInt(3)) {
               case 0 -> random.nextInt(2, 10);
               case 1 -> random.nextInt(10, 100);
               default -> random.nextInt(100, 1000);
            };
            yield word + number;
         }
      };
   }

   private String unusedNumberedName(ThreadLocalRandom random, Set<String> usedKeys) {
      String prefix = pick(WORDS, random).toLowerCase(Locale.ROOT) + "_";
      long number = random.nextInt(1000, 10_000);
      String name;
      do {
         name = prefix + Long.toString(number++, 36);
      } while (usedKeys.contains(name) || this.generatedNames.contains(name));
      return name;
   }

   private static String pick(String[] words, ThreadLocalRandom random) {
      return words[random.nextInt(words.length)];
   }

   private static String stem(String key) {
      return NON_LETTERS.matcher(key).replaceAll("");
   }

   private static boolean similar(String first, String second, int[] row) {
      if (first.regionMatches(0, second, 0, 3)
            || first.regionMatches(first.length() - 4, second, second.length() - 4, 4)) {
         return true;
      }
      if (Math.abs(first.length() - second.length()) > 2) {
         return false;
      }

      // A single row is enough to check whether two stems are within two edits.
      for (int column = 0; column <= first.length(); column++) {
         row[column] = column;
      }
      for (int line = 1; line <= second.length(); line++) {
         int diagonal = row[0];
         row[0] = line;
         int minimum = line;
         for (int column = 1; column <= first.length(); column++) {
            int above = row[column];
            int substitution = diagonal + (first.charAt(column - 1) == second.charAt(line - 1) ? 0 : 1);
            row[column] = Math.min(substitution, 1 + Math.min(above, row[column - 1]));
            minimum = Math.min(minimum, row[column]);
            diagonal = above;
         }
         if (minimum > 2) {
            return false;
         }
      }
      return row[first.length()] <= 2;
   }

   private enum Style {
      SHORT, FANTASY, COMPOUND, UNDERSCORE, NUMBERED
   }
}
