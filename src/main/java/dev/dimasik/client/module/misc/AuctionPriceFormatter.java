package dev.dimasik.client.module.misc;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;

/** Formats auction prices in lore while keeping the text's original styles. */
final class AuctionPriceFormatter {
   private static final int FLAGS = Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE;
   private static final String AMOUNT = "([0-9][\\d\\s\\u00a0,.]{2,}[0-9])";
   private static final Pattern LABELED_PRICE = Pattern.compile(
           "(?:цен[аa](?:\\s+за\\s+(?:1\\s*)?(?:шт(?:уку|\\.)?|предмет))?|стоимость)\\s*:?\\s*(?:§.)*\\$?" + AMOUNT, FLAGS);
   private static final Pattern DOLLAR_PRICE = Pattern.compile("\\$\\s*(?:§.)*" + AMOUNT, FLAGS);
   private static final Pattern SUFFIX_PRICE = Pattern.compile(AMOUNT + "\\s*(?:§.)*(?:монет|\\$|руб|coins)", FLAGS);

   private AuctionPriceFormatter() {
   }

   static void formatLore(ItemStack stack) {
      ItemLore lore = stack.get(DataComponents.LORE);
      if (lore == null || lore.lines().isEmpty()) return;

      List<Component> changed = null;
      List<Component> lines = lore.lines();
      for (int i = 0; i < lines.size(); i++) {
         Component formatted = formatLine(lines.get(i));
         if (formatted != lines.get(i)) {
            if (changed == null) changed = new ArrayList<>(lines);
            changed.set(i, formatted);
         }
      }
      if (changed != null) stack.set(DataComponents.LORE, new ItemLore(changed));
   }

   static List<Component> formatLines(List<Component> lines) {
      List<Component> changed = null;
      for (int i = 0; i < lines.size(); i++) {
         Component formatted = formatLine(lines.get(i));
         if (formatted != lines.get(i)) {
            if (changed == null) changed = new ArrayList<>(lines);
            changed.set(i, formatted);
         }
      }
      return changed == null ? lines : changed;
   }

   static Component formatLine(Component line) {
      if (line == null) return null;
      String text = line.getString();
      List<Replacement> replacements = new ArrayList<>();
      collect(text, LABELED_PRICE, replacements);
      collect(text, DOLLAR_PRICE, replacements);
      collect(text, SUFFIX_PRICE, replacements);
      if (replacements.isEmpty()) return line;
      replacements.sort(Comparator.comparingInt(Replacement::start));

      List<Style> styles = new ArrayList<>(text.length());
      line.visit((style, part) -> {
         for (int i = 0; i < part.length(); i++) styles.add(style);
         return Optional.empty();
      }, Style.EMPTY);
      if (styles.size() != text.length()) return line;

      MutableComponent result = Component.empty();
      StringBuilder run = new StringBuilder();
      Style runStyle = null;
      int position = 0;
      for (Replacement replacement : replacements) {
         if (replacement.start() < position) continue;
         while (position < replacement.start()) {
            Style style = styles.get(position);
            if (runStyle != null && !runStyle.equals(style)) {
               result.append(Component.literal(run.toString()).setStyle(runStyle));
               run.setLength(0);
            }
            runStyle = style;
            run.append(text.charAt(position++));
         }
         if (!run.isEmpty()) {
            result.append(Component.literal(run.toString()).setStyle(runStyle));
            run.setLength(0);
         }
         runStyle = null;
         result.append(Component.literal(replacement.value()).setStyle(styles.get(replacement.start())));
         position = replacement.end();
      }
      while (position < text.length()) {
         Style style = styles.get(position);
         if (runStyle != null && !runStyle.equals(style)) {
            result.append(Component.literal(run.toString()).setStyle(runStyle));
            run.setLength(0);
         }
         runStyle = style;
         run.append(text.charAt(position++));
      }
      if (!run.isEmpty()) result.append(Component.literal(run.toString()).setStyle(runStyle));
      return result;
   }

   private static void collect(String text, Pattern pattern, List<Replacement> replacements) {
      Matcher matcher = pattern.matcher(text);
      while (matcher.find()) {
         String formatted = formatDigits(matcher.group(1));
         if (formatted != null) replacements.add(new Replacement(matcher.start(1), matcher.end(1), formatted));
      }
   }

   private static String formatDigits(String raw) {
      try {
         String clean = raw.replaceAll("§.", "").replaceAll("[\\s\\u00a0,]", "");
         if (clean.matches("\\d{1,3}(?:\\.\\d{3})+")) clean = clean.replace(".", "");
         BigDecimal value = new BigDecimal(clean);
         NumberFormat format = NumberFormat.getNumberInstance(Locale.US);
         format.setMaximumFractionDigits(Math.max(0, value.scale()));
         String formatted = format.format(value);
         return raw.trim().equals(formatted) ? null : formatted;
      } catch (NumberFormatException ignored) {
         return null;
      }
   }

   private record Replacement(int start, int end, String value) {
   }
}
