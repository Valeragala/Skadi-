package dev.dimasik.client.module.misc;

import dev.dimasik.client.module.Category;
import dev.dimasik.client.module.Module;
import dev.dimasik.client.setting.impl.IntegerSetting;
import dev.dimasik.client.setting.impl.ModeSetting;
import dev.dimasik.client.setting.impl.MultiChoiceSetting;
import dev.dimasik.client.setting.impl.SliderSetting;
import dev.dimasik.client.system.core.ModuleEntry;
import dev.dimasik.client.system.core.ClientUserRecord;
import dev.dimasik.client.system.event.AhEvent;
import dev.dimasik.client.system.ui.ThemeEditor;
import dev.dimasik.client.system.combat.AimAssistEvent3;
import dev.dimasik.client.system.combat.AimAssistEvent;
import dev.dimasik.client.system.feature.AiTesterUtils;
import dev.dimasik.client.system.event.AhEvent2;
import dev.dimasik.client.system.social.IrcComponent2;
import dev.dimasik.client.system.social.IrcComponent5;
import dev.dimasik.client.system.social.radmin.RadminParty;
import dev.dimasik.client.system.ui.ThemeColorRole;
import dev.dimasik.client.system.inventory.ArrowsComponent;
import java.util.Map;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public final class Party extends Module {
   private final IntegerSetting f_5136;
   private final IntegerSetting f_5137;
   private final ModeSetting f_5138;
   private final SliderSetting f_5139;
   private final IrcComponent2 f_5140;
   private final AhEvent2<AhEvent> f_5141;
   private final AhEvent2<AimAssistEvent3> f_5142;
   private final AhEvent2<AimAssistEvent> f_5143;
   private final MultiChoiceSetting connection;

   public Party() {
      super("Party", "Общие метки через IRC или Radmin VPN", Category.MISC);
      connection = new MultiChoiceSetting("Соединение", new ModuleEntry("IRC"), new ModuleEntry("Radmin"));
      f_5136 = new IntegerSetting("Поставить метку");
      f_5137 = new IntegerSetting("Убрать свою метку");
      f_5138 = new ModeSetting("Название метки", "Метка");
      f_5139 = new SliderSetting("Время метки (сек)", 60.0F, 15.0F, 180.0F).m_828(5.0F);
      f_5140 = new IrcComponent2(this::markers, this::visible, this::entity);
      f_5141 = this::m_2091;
      f_5142 = event -> f_5140.m_7435(event, ThemeEditor.m_3820(ThemeColorRole.MAIN));
      f_5143 = event -> f_5140.m_7441(ThemeEditor.m_3820(ThemeColorRole.MAIN), event.m_6083());
      m_795(connection, f_5136, f_5137, f_5138, f_5139);
   }

   public boolean radminMode() { return connection.m_7568("Radmin"); }
   public void selectRadmin() { connection.m_1766("Radmin"); }
   public void selectIrc() { connection.m_1766("IRC"); RadminParty.get().stop(); }
   public void m_2086() { f_5140.m_7430(); }
   private Map<String, IrcComponent5.zTgXnNfGgpaJC7i2> markers() {
      return radminMode() ? RadminParty.get().markers() : ArrowsComponent.m_9905().m_9906();
   }
   private boolean visible(ClientUserRecord marker) {
      return radminMode() ? RadminParty.get().visible(marker) : ArrowsComponent.m_9905().m_9907(marker);
   }
   private LivingEntity entity(ClientUserRecord marker) {
      return radminMode() ? RadminParty.get().entity(marker) : ArrowsComponent.m_9905().m_9882(marker);
   }
   private void m_2091(AhEvent event) {
      if (f_11537.gui.screen() != null || f_11537.player == null || f_11537.level == null || event.m_2116() != 1) return;
      if (f_5137.m_8768() >= 0 && event.m_2117() == f_5137.m_8768()) clearMarker();
      else if (f_5136.m_8768() >= 0 && event.m_2117() == f_5136.m_8768()) placeMarker();
   }
   public void clearMarker() {
      if (radminMode()) RadminParty.get().clear(); else ArrowsComponent.m_9905().m_9881();
   }
   public boolean placeMarker() {
      if (f_11537.player == null || f_11537.level == null) return false;
      var irc = ArrowsComponent.m_9905();
      if (!radminMode()) {
         if (!irc.m_9914()) { AiTesterUtils.m_6731("Метка не отправлена: вы не состоите в .party."); return false; }
         long cooldown = irc.m_9922();
         if (cooldown > 0) { AiTesterUtils.m_6731(cooldown + ""); return false; }
      }
      HitResult block = f_11537.player.pick(256.0, 1.0F, false);
      Vec3 eye = f_11537.player.getEyePosition();
      Vec3 direction = f_11537.player.getViewVector(1.0F).scale(256.0);
      double limit = block.getType() == HitResult.Type.BLOCK ? eye.distanceToSqr(block.getLocation()) : 65536.0;
      EntityHitResult entity = ProjectileUtil.getEntityHitResult(f_11537.player, eye, eye.add(direction),
            f_11537.player.getBoundingBox().expandTowards(direction).inflate(1.0),
            target -> target instanceof LivingEntity living && living.isAlive() && !target.isSpectator(), limit);
      Vec3 position = f_11537.player.position().add(0.0, 0.035, 0.0);
      if (block instanceof BlockHitResult hit && block.getType() == HitResult.Type.BLOCK) {
         position = hit.getLocation().add(hit.getDirection().getStepX() * 0.035,
               hit.getDirection().getStepY() * 0.035, hit.getDirection().getStepZ() * 0.035);
      }
      StringBuilder label = new StringBuilder();
      f_5138.m_8768().strip().codePoints().filter(c -> !Character.isISOControl(c) && c != 167).limit(32).forEach(c -> {
         if (label.length() + Character.charCount(c) <= 32) label.appendCodePoint(c);
      });
      if (label.isEmpty()) label.append("Метка");
      int lifetime = Math.round(f_5139.m_8768() * 1000.0F);
      LivingEntity target = entity != null && entity.getEntity() instanceof LivingEntity living ? living : null;
      boolean sent = radminMode()
            ? RadminParty.get().place(label.toString(), position.x, position.y, position.z, lifetime, target)
            : target != null ? irc.m_9910(label.toString(), target, lifetime)
            : irc.m_9932(label.toString(), position.x, position.y, position.z, lifetime);
      if (!sent && !radminMode()) AiTesterUtils.m_6731("Метка не отправлена: данные игрока или группы ещё не готовы.");
      return sent;
   }
   @Override public void m_732() {
      f_5140.m_7430();
      if (radminMode()) RadminParty.get().stop();
   }
}
