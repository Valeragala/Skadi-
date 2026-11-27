package dev.dimasik.client.system.world;

import dev.dimasik.client.system.core.OutComponent;
import dev.dimasik.client.system.inventory.ItemInHandComponent2;

import dev.dimasik.client.system.render.RenderComponent7;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import net.minecraft.world.item.ItemStack;

public class LivingEntityMixinComponent {
   public static HashMap<String, Boolean> f_10578 = new HashMap<>();
   public static HashMap<String, Boolean> f_10579 = new HashMap<>();
   public static HashMap<String, Boolean> f_10580 = new HashMap<>();
   public static HashMap<String, Integer> f_10581 = new HashMap<>();
   public static HashMap<String, Object> f_10582 = new HashMap<>();
   public static HashMap<String, Boolean> f_10583 = new HashMap<>();
   public static final HashMap<String, Object> f_10584 = new HashMap<>();
   public static final List<ItemInHandComponent2> f_10585 = new ArrayList<>();
   public static final RenderComponent7 f_10586 = new RenderComponent7();
   public static final OutComponent f_10587 = new OutComponent();
   public static ItemStack f_10588 = ItemStack.EMPTY;
   public static ItemStack f_10589 = ItemStack.EMPTY;
   public static ItemStack f_10590 = ItemStack.EMPTY;
}
