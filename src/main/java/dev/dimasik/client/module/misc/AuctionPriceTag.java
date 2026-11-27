package dev.dimasik.client.module.misc;

/** Abbreviations match the auction price labels in XZ. */
final class AuctionPriceTag {
   private AuctionPriceTag() {}

   static String format(long price) {
      if (price < 1000L) return Long.toString(price);
      long unit;
      String suffix;
      if (price >= 1_000_000_000L) {
         unit = 1_000_000_000L;
         suffix = "млрд";
      } else if (price >= 1_000_000L) {
         unit = 1_000_000L;
         suffix = "м";
      } else {
         unit = 1_000L;
         suffix = "к";
      }
      long whole = price / unit;
      long decimal = price % unit / (unit / 10);
      return whole < 10 && decimal != 0 ? whole + "." + decimal + suffix : whole + suffix;
   }
}
