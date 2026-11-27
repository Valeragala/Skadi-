package dev.dimasik.client.system.chat;

import dev.dimasik.client.system.hud.HudAppearance;

import dev.dimasik.client.system.animation.BoundedAnimation;
import dev.dimasik.client.system.core.ElapsedTimer;

import dev.dimasik.client.system.hud.HudMode;

import lombok.Generated;
import net.minecraft.network.chat.Component;

public abstract class ChatBase {
   protected final Component f_26204;
   protected final long f_26205;
   protected final ElapsedTimer f_26206 = new ElapsedTimer();
   protected final BoundedAnimation f_26207;
   protected final BoundedAnimation f_26208;
   protected boolean f_26209;
   protected boolean f_26210;
   protected HudMode f_26211;
   private static final long f_26212 = 1500L;
   private static final float f_26213 = 10.0F;
   private static final float f_26214 = 7.0F;

   @Generated
   public Component m_7753() {
      return this.f_26204;
   }

   @Generated
   public BoundedAnimation m_7754() {
      return this.f_26207;
   }

   @Generated
   public ElapsedTimer m_7755() {
      return this.f_26206;
   }

   public abstract float m_1327();

   public void m_7756() {
      this.f_26209 = true;
   }

   protected void m_7757(float var1) {
      if (!this.f_26210) {
         this.f_26207.m_9281(var1);
         this.f_26210 = true;
      }
   }

   public ChatBase(Component var1) {
      this(var1, f_26212);
   }

   public abstract void m_1323(float x, float y, float offset);

   public void m_1323(float x, float y, float offset, HudAppearance.Style style) {
      this.m_1323(x, y, offset);
   }

   @Generated
   public HudMode m_7758() {
      return this.f_26211;
   }

   @Generated
   public BoundedAnimation m_7759() {
      return this.f_26208;
   }

   public boolean m_7760() {
      return this.f_26209 || this.f_26206.m_4463(this.f_26205);
   }

   @Generated
   public boolean m_7761() {
      return this.f_26210;
   }

   public abstract float m_1322();

   @Generated
   public long m_7762() {
      return this.f_26205;
   }

   public void m_7763(float var1, float var2) {
      this.m_1323(var1, var2, 0.0F);
   }

   @Generated
   public void m_7764(HudMode var1) {
      this.f_26211 = var1;
   }

   public ChatBase(Component var1, long var2) {
      this.f_26207 = new BoundedAnimation(0.0F, f_26213);
      this.f_26208 = new BoundedAnimation(0.0F, f_26214);
      this.f_26209 = false;
      this.f_26210 = false;
      this.f_26211 = HudMode.OTHER;
      this.f_26204 = var1;
      this.f_26205 = Math.max(1L, var2);
   }

   @Generated
   public boolean m_7765() {
      return this.f_26209;
   }
}
