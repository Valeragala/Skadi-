package dev.dimasik.client.system.basefinder;

import dev.dimasik.client.setting.impl.ItemListSetting;
import dev.dimasik.client.system.core.ModuleEntry;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/** Brokke's block order and priorities. Stable registry paths keep filter choices independent of client language. */
public final class BaseCatalog {
   public record Target(Block block, String name, int tier, ModuleEntry option) {
      public boolean enabled() {
         return option.m_1187();
      }

      public void enable(boolean value) {
         option.m_1183(value);
      }
   }

   private final Map<Block, Target> blocks = new LinkedHashMap<>();

   public Collection<Target> targets() {
      return blocks.values();
   }

   public Target selected(Block block) {
      Target target = blocks.get(block);
      return target != null && target.enabled() ? target : null;
   }

   public ItemListSetting setting() {
      ModuleEntry[] choices = targets().stream().map(Target::option).toArray(ModuleEntry[]::new);
      return new ItemListSetting("Блоки", choices).m_822(() -> false);
   }

   private void register(Block block, String name, int tier) {
      String key = BuiltInRegistries.BLOCK.getKey(block).getPath();
      blocks.put(block, new Target(block, name, tier, new ModuleEntry(key, true)));
   }

   public BaseCatalog() {
      register(Blocks.NETHERITE_BLOCK, "Незеритовый блок", 100);
      register(Blocks.ANCIENT_DEBRIS, "Древние обломки", 95);
      register(Blocks.BEACON, "Маяк", 95);
      register(Blocks.RESPAWN_ANCHOR, "Якорь возрождения", 90);
      register(Blocks.LODESTONE, "Магнетит", 90);
      register(Blocks.DIAMOND_BLOCK, "Алмазный блок", 90);
      register(Blocks.SPAWNER, "Спавнер", 90);
      register(Blocks.TRIAL_SPAWNER, "Спавнер испытаний", 85);
      register(Blocks.VAULT, "Хранилище", 85);
      register(Blocks.EMERALD_ORE, "Изумрудная руда", 85);
      register(Blocks.ENCHANTING_TABLE, "Стол зачарования", 85);
      register(Blocks.ENDER_CHEST, "Эндер-сундук", 85);
      register(Blocks.SPONGE, "Губка", 85);
      register(Blocks.SHULKER_BOX, "Шалкеровый ящик", 80);
      register(Blocks.DYED_SHULKER_BOX.white(), "Белый шалкеровый ящик", 80);
      register(Blocks.DYED_SHULKER_BOX.orange(), "Оранжевый шалкеровый ящик", 80);
      register(Blocks.DYED_SHULKER_BOX.magenta(), "Пурпурный шалкеровый ящик", 80);
      register(Blocks.DYED_SHULKER_BOX.lightBlue(), "Голубой шалкеровый ящик", 80);
      register(Blocks.DYED_SHULKER_BOX.yellow(), "Желтый шалкеровый ящик", 80);
      register(Blocks.DYED_SHULKER_BOX.lime(), "Лаймовый шалкеровый ящик", 80);
      register(Blocks.DYED_SHULKER_BOX.pink(), "Розовый шалкеровый ящик", 80);
      register(Blocks.DYED_SHULKER_BOX.gray(), "Серый шалкеровый ящик", 80);
      register(Blocks.DYED_SHULKER_BOX.lightGray(), "Светло-серый шалкеровый ящик", 80);
      register(Blocks.DYED_SHULKER_BOX.cyan(), "Бирюзовый шалкеровый ящик", 80);
      register(Blocks.DYED_SHULKER_BOX.purple(), "Фиолетовый шалкеровый ящик", 80);
      register(Blocks.DYED_SHULKER_BOX.blue(), "Синий шалкеровый ящик", 80);
      register(Blocks.DYED_SHULKER_BOX.brown(), "Коричневый шалкеровый ящик", 80);
      register(Blocks.DYED_SHULKER_BOX.green(), "Зеленый шалкеровый ящик", 80);
      register(Blocks.DYED_SHULKER_BOX.red(), "Красный шалкеровый ящик", 80);
      register(Blocks.DYED_SHULKER_BOX.black(), "Черный шалкеровый ящик", 80);
      register(Blocks.CHEST, "Сундук", 75);
      register(Blocks.TRAPPED_CHEST, "Сундук-ловушка", 75);
      register(Blocks.HOPPER, "Воронка", 75);
      register(Blocks.BREWING_STAND, "Варочная стойка", 75);
      register(Blocks.ANVIL, "Наковальня", 75);
      register(Blocks.CHIPPED_ANVIL, "Поврежденная наковальня", 70);
      register(Blocks.DAMAGED_ANVIL, "Сильно поврежденная наковальня", 70);
      register(Blocks.BARREL, "Бочка", 70);
      register(Blocks.DISPENSER, "Раздатчик", 70);
      register(Blocks.DROPPER, "Выбрасыватель", 65);
      register(Blocks.TNT, "ТНТ", 65);
      register(Blocks.POWERED_RAIL, "Энергорельсы", 65);
      register(Blocks.CHORUS_FLOWER, "Цветок хоруса", 60);
      register(Blocks.END_STONE, "Эндерняк", 60);
      register(Blocks.CRAFTER, "Авто-верстак", 75);
      register(Blocks.CRYING_OBSIDIAN, "Плачущий обсидиан", 50);
      register(Blocks.BLAST_FURNACE, "Плавильная печь", 50);
      register(Blocks.SMOKER, "Коптильня", 50);
      register(Blocks.FURNACE, "Печь", 45);
      register(Blocks.BOOKSHELF, "Книжная полка", 45);
      register(Blocks.CHISELED_BOOKSHELF, "Резная книжная полка", 45);
      register(Blocks.IRON_DOOR, "Железная дверь", 45);

      for (Block b : Blocks.COPPER_DOOR.asList()) {
         register(b, b.getName().getString(), 42);
      }

      register(Blocks.OAK_DOOR, "Дубовая дверь", 40);
      register(Blocks.SPRUCE_DOOR, "Еловая дверь", 40);
      register(Blocks.BIRCH_DOOR, "Березовая дверь", 40);
      register(Blocks.JUNGLE_DOOR, "Тропическая дверь", 40);
      register(Blocks.ACACIA_DOOR, "Акациевая дверь", 40);
      register(Blocks.DARK_OAK_DOOR, "Дверь из темного дуба", 40);
      register(Blocks.PALE_OAK_DOOR, "Дверь из бледного дуба", 40);
      register(Blocks.MANGROVE_DOOR, "Мангровая дверь", 40);
      register(Blocks.CHERRY_DOOR, "Вишневая дверь", 40);
      register(Blocks.BAMBOO_DOOR, "Бамбуковая дверь", 40);
      register(Blocks.CRIMSON_DOOR, "Багровая дверь", 40);
      register(Blocks.WARPED_DOOR, "Искаженная дверь", 40);
      register(Blocks.DARK_OAK_TRAPDOOR, "Люк темного дуба", 35);
      register(Blocks.SPRUCE_TRAPDOOR, "Еловый люк", 35);
      register(Blocks.OAK_TRAPDOOR, "Дубовый люк", 35);
      register(Blocks.BIRCH_TRAPDOOR, "Березовый люк", 35);
      register(Blocks.JUNGLE_TRAPDOOR, "Тропический люк", 35);
      register(Blocks.ACACIA_TRAPDOOR, "Акациевый люк", 35);
      register(Blocks.CRIMSON_TRAPDOOR, "Багровый люк", 35);
      register(Blocks.WARPED_TRAPDOOR, "Искаженный люк", 35);
      register(Blocks.OBSIDIAN, "Обсидиан", 35);
      register(Blocks.REDSTONE_WIRE, "Редстоун пыль", 35);
      register(Blocks.REDSTONE_TORCH, "Редстоун факел", 35);
      register(Blocks.REDSTONE_WALL_TORCH, "Настенный редстоун факел", 35);
      register(Blocks.TARGET, "Мишень", 50);
      register(Blocks.SOUL_SAND, "Песок душ", 30);
      register(Blocks.COCOA, "Какао", 30);
      register(Blocks.CACTUS, "Кактус", 30);
      register(Blocks.SUGAR_CANE, "Сахарный тростник", 25);
      register(Blocks.ICE, "Лед", 25);
      register(Blocks.PACKED_ICE, "Плотный лед", 30);
      register(Blocks.BLUE_ICE, "Синий лед", 40);
      register(Blocks.FROSTED_ICE, "Тающий лед", 25);
      register(Blocks.FARMLAND, "Вспаханная земля", 20);
      register(Blocks.GLASS, "Стекло", 15);
      register(Blocks.TORCH, "Факел", 15);
      register(Blocks.WALL_TORCH, "Настенный факел", 15);
      register(Blocks.SOUL_TORCH, "Факел душ", 15);
      register(Blocks.SOUL_WALL_TORCH, "Настенный факел душ", 15);
      register(Blocks.LANTERN, "Фонарь", 18);
      register(Blocks.SOUL_LANTERN, "Фонарь душ", 18);
      register(Blocks.STONE_SLAB, "Каменная плита", 10);
      register(Blocks.COBBLESTONE_SLAB, "Булыжная плита", 10);
      register(Blocks.OAK_SLAB, "Дубовая плита", 10);
      register(Blocks.SPRUCE_SLAB, "Еловая плита", 10);
      register(Blocks.BIRCH_SLAB, "Березовая плита", 10);
      register(Blocks.JUNGLE_SLAB, "Тропическая плита", 10);
      register(Blocks.ACACIA_SLAB, "Акациевая плита", 10);
      register(Blocks.DARK_OAK_SLAB, "Плита темного дуба", 10);
      register(Blocks.OAK_BUTTON, "Дубовая кнопка", 8);
      register(Blocks.SPRUCE_BUTTON, "Еловая кнопка", 8);
      register(Blocks.BIRCH_BUTTON, "Березовая кнопка", 8);
      register(Blocks.JUNGLE_BUTTON, "Тропическая кнопка", 8);
      register(Blocks.ACACIA_BUTTON, "Акациевая кнопка", 8);
      register(Blocks.DARK_OAK_BUTTON, "Кнопка из темного дуба", 8);
      register(Blocks.MANGROVE_BUTTON, "Мангровая кнопка", 8);
      register(Blocks.CHERRY_BUTTON, "Вишневая кнопка", 8);
      register(Blocks.PALE_OAK_BUTTON, "Кнопка из бледного дуба", 8);
      register(Blocks.BAMBOO_BUTTON, "Бамбуковая кнопка", 8);
      register(Blocks.CRIMSON_BUTTON, "Багровая кнопка", 8);
      register(Blocks.WARPED_BUTTON, "Искаженная кнопка", 8);
      register(Blocks.STONE_BUTTON, "Каменная кнопка", 8);
      register(Blocks.POLISHED_BLACKSTONE_BUTTON, "Чернитная кнопка", 8);
      register(Blocks.PUMPKIN, "Тыква", 5);
      register(Blocks.SAND, "Песок", 5);
   }
}
