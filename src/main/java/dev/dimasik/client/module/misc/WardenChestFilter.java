package dev.dimasik.client.module.misc;

import java.util.Locale;
import java.util.Set;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.util.StringUtil;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;

/** Item and screen rules from Toshiba's ChestStealer Warden mode. */
final class WardenChestFilter {
   private static final Set<String> BLACKLIST = Set.of(
      "anvil", "chipped_anvil", "damaged_anvil",
      "coast_armor_trim_smithing_template", "dune_armor_trim_smithing_template",
      "eye_armor_trim_smithing_template", "host_armor_trim_smithing_template",
      "raiser_armor_trim_smithing_template", "rib_armor_trim_smithing_template",
      "sentry_armor_trim_smithing_template", "shaper_armor_trim_smithing_template",
      "snout_armor_trim_smithing_template", "spire_armor_trim_smithing_template",
      "tide_armor_trim_smithing_template", "vex_armor_trim_smithing_template",
      "ward_armor_trim_smithing_template", "wayfinder_armor_trim_smithing_template",
      "wild_armor_trim_smithing_template", "bolt_armor_trim_smithing_template",
      "flow_armor_trim_smithing_template", "sculk_catalyst", "sculk_sensor",
      "disc_fragment_5", "white_banner", "enchanting_table", "sculk", "bow",
      "trident", "cookie", "vex_spawn_egg", "cat_spawn_egg",
      "blaze_spawn_egg", "shulker_spawn_egg", "piglin_spawn_egg", "zombie_spawn_egg",
      "creeper_spawn_egg", "vindicator_spawn_egg", "end_crystal"
   );

   private WardenChestFilter() {}

   static boolean isAllowedTitle(String rawTitle) {
      if (rawTitle == null) return false;
      String title = StringUtil.stripColor(rawTitle).toLowerCase(Locale.ROOT)
         .replace('ё', 'е').replaceAll("[^а-яa-z0-9\\s/]", " ").replaceAll("\\s+", " ").trim();
      return !title.contains("аукцион") && !title.contains("категори") && !title.contains("выбор")
         && !title.contains("поиск") && !title.contains("меню") && !title.contains("хранилищ")
         && !title.contains("клан") && !title.matches(".*\\d+/\\d+.*")
         && !title.contains("явная") && !title.contains("пыль");
   }

   static boolean shouldTake(ItemStack stack) {
      if (stack == null || stack.isEmpty() || stack.is(Items.ARROW) || stack.is(Items.SPECTRAL_ARROW)) return false;
      Identifier id = BuiltInRegistries.ITEM.getKey(stack.getItem());
      if (id != null && "minecraft".equals(id.getNamespace()) && BLACKLIST.contains(id.getPath())) return false;
      if (!stack.is(Items.TIPPED_ARROW)) return true;
      PotionContents contents = stack.get(DataComponents.POTION_CONTENTS);
      if (contents == null) return false;
      boolean slownessX = false;
      boolean miningFatigueIII = false;
      for (MobEffectInstance effect : contents.getAllEffects()) {
         if (effect.getEffect().equals(MobEffects.SLOWNESS) && effect.getAmplifier() == 9) slownessX = true;
         if (effect.getEffect().equals(MobEffects.MINING_FATIGUE) && effect.getAmplifier() == 2) miningFatigueIII = true;
      }
      return slownessX && miningFatigueIII;
   }
}
