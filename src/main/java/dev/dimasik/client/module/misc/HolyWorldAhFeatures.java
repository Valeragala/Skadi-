package dev.dimasik.client.module.misc;

import dev.dimasik.client.setting.Setting;
import dev.dimasik.client.setting.impl.*;
import dev.dimasik.client.system.core.ModuleEntry;
import dev.dimasik.client.module.autobuy.holyworld.*;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.*;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.ItemEnchantments;

/** Brokke's HolyWorld auction options, isolated from the existing default mode. */
final class HolyWorldAhFeatures {
    private final Minecraft mc = Minecraft.getInstance();
    private final AhHelper owner;
    final ColorSetting cheap = new ColorSetting("Цвет дешевого", 0x8c40ff40).m_822(this::enabled);
    final CheckboxSetting armor = new CheckboxSetting("Целая броня", false).m_822(this::enabled);
    final ColorSetting armorColor = new ColorSetting("Цвет целой брони", 0x8c00c8ff).m_822(() -> enabled() && armor.m_8768());
    final CheckboxSetting sword = new CheckboxSetting("Меч Остр 7", false).m_822(this::enabled);
    final ColorSetting swordColor = new ColorSetting("Цвет меча Остр 7", 0x8cff5050).m_822(() -> enabled() && sword.m_8768());
    final CheckboxSetting potion = new CheckboxSetting("Зелье Силы 6", false).m_822(this::enabled);
    final ColorSetting potionColor = new ColorSetting("Цвет зелья силы 6", 0x8cff8c00).m_822(() -> enabled() && potion.m_8768());
    final CheckboxSetting spheres = new CheckboxSetting("Показывать сферы", false).m_822(this::enabled);
    final ItemListSetting sphereTypes = new ItemListSetting("Сферы", new ModuleEntry("Урон 3 Броня 2", true), new ModuleEntry("Броня 3 Урон 2", true)).m_822(() -> enabled() && spheres.m_8768());
    final ColorSetting damageColor = new ColorSetting("Цвет сферы Урон 3", 0x8cb446ff).m_822(() -> enabled() && spheres.m_8768() && sphereTypes.m_7145("Урон 3 Броня 2"));
    final ColorSetting defenseColor = new ColorSetting("Цвет сферы Броня 3", 0x8c46aaff).m_822(() -> enabled() && spheres.m_8768() && sphereTypes.m_7145("Броня 3 Урон 2"));
    final CheckboxSetting quick = new CheckboxSetting("Быстрая покупка (Shift + ЛКМ)", true).m_822(this::enabled);
    final CheckboxSetting confirm = new CheckboxSetting("Автоподтверждение", true).m_822(this::enabled);
    final CheckboxSetting sell = new CheckboxSetting("Продажа", true).m_822(this::enabled);
    final MultiChoiceSetting priceMode = new MultiChoiceSetting("Поиск цены", new ModuleEntry("/ah sell auto"), new ModuleEntry("/ah search")).m_822(() -> enabled() && sell.m_8768());
    final SliderSetting discount = new SliderSetting("Скидка", .95f, .1f, 1f).m_828(.01f).m_822(() -> enabled() && sell.m_8768());
    final IntegerSetting sellKey = new IntegerSetting("Кнопка продажи HW", () -> enabled() && sell.m_8768());
    private final ItemEntry damageSphere = new ItemEntry("minecraft:player_head", "Мифическая сфера (Урон 3)", 0);
    private final ItemEntry defenseSphere = new ItemEntry("minecraft:player_head", "Мифическая сфера (Броня 3)", 0);
    private Lot pending;
    private ItemStack sellStack = ItemStack.EMPTY;
    private long pendingAt, sellAt, sellTotal;
    private int sellStage;

    HolyWorldAhFeatures(AhHelper owner) { this.owner = owner; }
    private boolean enabled() { return owner.isHolyWorld(); }
    Setting<?>[] settings() { return new Setting<?>[]{cheap, armor, armorColor, sword, swordColor, potion, potionColor, spheres, sphereTypes, damageColor, defenseColor, quick, confirm, sell, priceMode, discount, sellKey}; }
    private static final java.util.regex.Pattern POTION_STRENGTH = java.util.regex.Pattern.compile("(?s).*(?:сила|strength)\\s*(?:iii|3).*?(?:06:00|6:00).*");
    private static final java.util.regex.Pattern DURABILITY = java.util.regex.Pattern.compile("(?iu)(?:прочность|durability)\\s*:?\\s*(\\d+)\\s*/\\s*(\\d+)");
    private static final Map<String, java.util.regex.Pattern> ENCHANT_PATTERNS = new java.util.concurrent.ConcurrentHashMap<>();
    /** Тултіп будується дорого, тому в межах одного аналізу сторінки рахуємо його для предмета лише раз. */
    private final Map<ItemStack, String> tooltipCache = new IdentityHashMap<>();

    int settingsKey() {
        if (!enabled()) return 0;
        return Objects.hash(cheap.m_8768(), armor.m_8768(), armorColor.m_8768(), sword.m_8768(), swordColor.m_8768(),
            potion.m_8768(), potionColor.m_8768(), spheres.m_8768(), sphereTypes.m_7145("Урон 3 Броня 2"), sphereTypes.m_7145("Броня 3 Урон 2"),
            damageColor.m_8768(), defenseColor.m_8768());
    }
    void reset() { pending = null; sellStack = ItemStack.EMPTY; pendingAt = sellAt = sellTotal = 0; sellStage = 0; }

    void addHighlights(List<Slot> slots, Map<Integer,Integer> colors) {
        try { addHighlights0(slots, colors); } finally { tooltipCache.clear(); }
    }

    private void addHighlights0(List<Slot> slots, Map<Integer,Integer> colors) {
        Slot[] best = new Slot[8]; double[] prices = new double[8]; Arrays.fill(prices, Double.POSITIVE_INFINITY);
        for (Slot slot : slots) {
            ItemStack stack = slot.getItem(); long total = HolyWorldAuctionPrice.total(stack);
            if (stack.isEmpty() || total <= 0) continue;
            double unit = (double)total / HolyWorldAuctionPrice.count(stack);
            consider(best, prices, 0, slot, unit);
            String id = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
            int idx = id.endsWith("_helmet") ? 1 : id.endsWith("_chestplate") ? 2 : id.endsWith("_leggings") ? 3 : id.endsWith("_boots") ? 4 : -1;
            if (armor.m_8768() && idx > 0 && wholeArmor(stack) && (enchant(stack, Enchantments.PROTECTION) >= 5 || enchantLore(stack, "защита|protection", 5))) consider(best,prices,idx,slot,unit);
            if (sword.m_8768() && id.endsWith("_sword") && (enchant(stack, Enchantments.SHARPNESS) >= 7 || enchantLore(stack, "острота|sharpness", 7))) consider(best,prices,5,slot,unit);
            PotionContents contents = stack.get(DataComponents.POTION_CONTENTS);
            if (potion.m_8768() && id.contains("potion")) {
                boolean match = false;
                if (contents != null) for (var effect : contents.getAllEffects()) if (effect.getEffect().equals(MobEffects.STRENGTH) && effect.getAmplifier() >= 2 && effect.getDuration() >= 7000 && effect.getDuration() <= 7400) { match = true; break; }
                String text = tooltip(stack);
                if (match || POTION_STRENGTH.matcher(text).matches()) consider(best,prices,6,slot,unit);
            }
            if (spheres.m_8768()) {
                Lot lot = PriceParser.parseForMatch(stack);
                if (lot != null && sphereTypes.m_7145("Урон 3 Броня 2") && ItemMatcher.matches(damageSphere, lot)) consider(best,prices,7,slot,unit);
            }
        }
        if (best[0] != null) colors.put(best[0].index, cheap.m_8768());
        for (int i=1;i<=4;i++) if (best[i]!=null) colors.put(best[i].index, armorColor.m_8768());
        if (best[5]!=null) colors.put(best[5].index,swordColor.m_8768());
        if (best[6]!=null) colors.put(best[6].index,potionColor.m_8768());
        if (best[7]!=null) colors.put(best[7].index,damageColor.m_8768());
        if (spheres.m_8768() && sphereTypes.m_7145("Броня 3 Урон 2")) {
            Slot bestDefense = null; double cheapest = Double.POSITIVE_INFINITY;
            for (Slot slot : slots) { ItemStack stack=slot.getItem(); long total=HolyWorldAuctionPrice.total(stack); if (total<=0) continue;
                Lot lot=PriceParser.parseForMatch(stack); double unit=(double)total/HolyWorldAuctionPrice.count(stack);
                if (lot!=null && unit<cheapest && ItemMatcher.matches(defenseSphere,lot)) { cheapest=unit; bestDefense=slot; }
            }
            if (bestDefense!=null) colors.put(bestDefense.index,defenseColor.m_8768());
        }
    }
    private static void consider(Slot[] best,double[] prices,int i,Slot s,double value) { if (value < prices[i]) { prices[i]=value; best[i]=s; } }
    private static int enchant(ItemStack stack, net.minecraft.resources.ResourceKey<net.minecraft.world.item.enchantment.Enchantment> key) {
        ItemEnchantments data=stack.get(DataComponents.ENCHANTMENTS); if (data!=null) for (var e:data.entrySet()) if (e.getKey().is(key)) return e.getIntValue(); return 0;
    }
    private String tooltip(ItemStack stack) {
        return tooltipCache.computeIfAbsent(stack, this::buildTooltip);
    }
    private String buildTooltip(ItemStack stack) {
        StringBuilder out = new StringBuilder(stack.getHoverName().getString());
        try { for (var line : stack.getTooltipLines(net.minecraft.world.item.Item.TooltipContext.EMPTY, mc.player, net.minecraft.world.item.TooltipFlag.NORMAL)) out.append('\n').append(line.getString()); }
        catch (RuntimeException ignored) { }
        var lore = stack.get(DataComponents.LORE); if (lore != null) for (var line : lore.lines()) out.append('\n').append(line.getString());
        return out.toString().replaceAll("§.", "").toLowerCase(Locale.ROOT);
    }
    private boolean enchantLore(ItemStack stack, String name, int level) {
        String text = tooltip(stack);
        String roman = level == 5 ? "v" : "vii";
        return ENCHANT_PATTERNS.computeIfAbsent(name + "#" + level, k -> java.util.regex.Pattern.compile("(?iu)(?<![\\p{L}])(?:" + name + ")\\s*:?\\s*(?:" + level + "|" + roman + ")(?![\\p{L}\\p{N}])")).matcher(text).find();
    }
    private boolean wholeArmor(ItemStack stack) {
        int max = stack.getMaxDamage();
        if (max > 0 && max - stack.getDamageValue() <= max * .4) return false;
        var matcher = DURABILITY.matcher(tooltip(stack));
        if (matcher.find()) try { long current = Long.parseLong(matcher.group(1)), maximum = Long.parseLong(matcher.group(2)); return maximum <= 0 || current > maximum * .4; } catch (NumberFormatException ignored) { return false; }
        return true;
    }
    boolean click(AbstractContainerScreen<?> screen, Slot slot, int slotId, int button, ContainerInput action) {
        if (!enabled() || !quick.m_8768() || mc.player==null || mc.gameMode==null || !(screen.getMenu() instanceof ChestMenu menu)
            || !isAuction(screen) || slot==null || slotId<0 || slotId>=Math.min(45,menu.getRowCount()*9-9) || button!=0 || action!=ContainerInput.QUICK_MOVE) return false;
        Lot lot=PriceParser.parse(slotId, slot.getItem()); if (lot==null || lot.barrier || lot.purchaseCost()<=0) return false;
        pending=lot; pendingAt=System.currentTimeMillis(); mc.gameMode.handleContainerInput(menu.containerId,slotId,0,ContainerInput.PICKUP,mc.player); return true;
    }
    void key(int key) {
        if (!enabled() || !sell.m_8768() || key<0 || key!=sellKey.m_8768() || mc.player==null || mc.player.connection==null || sellStage!=0) return;
        ItemStack hand=mc.player.getMainHandItem(); if(hand.isEmpty()) return;
        sellStack=hand.copy(); sellAt=System.currentTimeMillis(); sellStage=priceMode.m_7568("/ah sell auto") ? 1 : 2;
        mc.player.connection.sendCommand(sellStage==1 ? "ah sell auto" : "ah search");
    }
    void message(String message) {
        if (!enabled() || mc.player==null || mc.player.connection==null || message==null) return;
        String text=message.replaceAll("§.","").trim().toLowerCase(Locale.ROOT);
        if (text.contains("введите /ah sell auto confirm") && confirm.m_8768() && (sellStage==0 || sellStage==1)) {
            if (dev.dimasik.client.DimasikClient.m_9057().m_9049().m_2801().m_3503().isAutoSellBusy()) return;
            if (sellStage==1 && !ItemStack.matches(sellStack,mc.player.getMainHandItem())) { reset(); return; }
            mc.player.connection.sendCommand("ah sell auto confirm"); reset();
        }
    }
    void tick() {
        if (!enabled() || mc.player==null || mc.level==null || mc.gameMode==null) { reset(); return; }
        long now=System.currentTimeMillis();
        if (pending!=null) {
            if (now-pendingAt>2000) pending=null;
            else if (mc.gui.screen() instanceof AbstractContainerScreen<?> screen && isConfirmation(screen)) {
                AbstractContainerMenu menu=screen.getMenu(); int count=Math.max(0,menu.slots.size()-36); Lot actual=null; int yes=-1;
                for(int i=0;i<count;i++) { ItemStack stack=menu.getSlot(i).getItem(); String id=net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
                    if(id.contains("lime_stained_glass") || id.contains("green_stained_glass") || id.contains("lime_concrete") || id.contains("lime_wool") || id.contains("green_wool")) yes=i;
                    Lot lot=PriceParser.parse(i,stack); if(lot!=null && !lot.barrier && pending.itemId.equals(lot.itemId)) actual=lot;
                }
                if(yes>=0 && actual!=null && actual.itemId.equals(pending.itemId) && actual.count==pending.count && actual.purchaseCost()==pending.purchaseCost()
                    && (actual.seller.isBlank() || actual.seller.equalsIgnoreCase(pending.seller)) && Objects.equals(actual.name,pending.name)) {
                    mc.gameMode.handleContainerInput(menu.containerId,yes,0,ContainerInput.PICKUP,mc.player); pending=null;
                }
            }
        }
        if(sellStage==0) return;
        if(now-sellAt>5000 || !ItemStack.matches(sellStack,mc.player.getMainHandItem())) { reset(); return; }
        if(sellStage==2 && now-sellAt>=250 && mc.gui.screen() instanceof AbstractContainerScreen<?> screen && isAuction(screen)) {
            long min=Long.MAX_VALUE; int count=Math.min(45,Math.max(0,screen.getMenu().slots.size()-36));
            for(int i=0;i<count;i++) { ItemStack stack=screen.getMenu().getSlot(i).getItem(); if(!sameItem(sellStack,stack)) continue;
                long total=HolyWorldAuctionPrice.total(stack); if(total>0) min=Math.min(min,total/Math.max(1,HolyWorldAuctionPrice.count(stack))); }
            if(min!=Long.MAX_VALUE && min>0) { double total=(double)min*sellStack.getCount()*discount.m_8768(); if(total>0 && total<=Long.MAX_VALUE) { sellTotal=Math.max(1L,(long)Math.floor(total)); mc.player.closeContainer(); sellStage=3; sellAt=now; } }
        } else if(sellStage==3 && now-sellAt>=250 && mc.gui.screen()==null) { mc.player.connection.sendCommand("ah sell "+sellTotal); reset(); }
    }
    private static boolean sameItem(ItemStack a,ItemStack b) { if(a.isEmpty() || b.isEmpty()) return false; ItemStack x=a.copy(),y=b.copy(); x.remove(DataComponents.LORE); y.remove(DataComponents.LORE); return ItemStack.isSameItemSameComponents(x,y); }
    private static boolean isAuction(AbstractContainerScreen<?> s) { String t=s.getTitle().getString().toLowerCase(Locale.ROOT); return t.contains("аукцион") || t.contains("auction") || t.contains("поиск"); }
    private static boolean isConfirmation(AbstractContainerScreen<?> s) { String t=s.getTitle().getString().toLowerCase(Locale.ROOT); return t.contains("покупк") || t.contains("подтвержд") || t.contains("confirm") || t.contains("purchase"); }
}
