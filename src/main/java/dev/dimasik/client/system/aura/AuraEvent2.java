package dev.dimasik.client.system.aura;

import dev.dimasik.client.system.event.CancellableEvent;
import dev.dimasik.client.system.event.ClientEvent;


import lombok.Generated;

public class AuraEvent2 extends CancellableEvent implements ClientEvent {
   private float f_25493;
   private float f_25494;
   private boolean f_25495;
   private boolean f_25496;
   private boolean f_25497;
   private boolean f_25498;
   private boolean f_25499;
   private boolean f_25500;
   private boolean f_25501;

   @Generated
   public AuraEvent2(float var1, float var2, boolean var3, boolean var4, boolean var5, boolean var6, boolean var7, boolean var8, boolean var9) {
      this.f_25493 = var1;
      this.f_25494 = var2;
      this.f_25495 = var3;
      this.f_25496 = var4;
      this.f_25497 = var5;
      this.f_25498 = var6;
      this.f_25499 = var7;
      this.f_25500 = var8;
      this.f_25501 = var9;
   }

   @Generated
   public void m_7587(boolean var1) {
      this.f_25495 = var1;
   }

   @Generated
   public float m_7588() {
      return this.f_25493;
   }

   @Generated
   public boolean m_7589() {
      return this.f_25496;
   }

   @Generated
   public void m_7590(float var1) {
      this.f_25493 = var1;
   }

   @Generated
   public boolean m_7591() {
      return this.f_25501;
   }

   @Generated
   public void m_7592(boolean var1) {
      this.f_25500 = var1;
   }

   @Generated
   public void m_7593(boolean var1) {
      this.f_25501 = var1;
   }

   @Generated
   public void m_7594(boolean var1) {
      this.f_25498 = var1;
   }

   @Generated
   public boolean m_7595() {
      return this.f_25495;
   }

   @Generated
   public void m_7596(float var1) {
      this.f_25494 = var1;
   }

   @Generated
   public void m_7597(boolean var1) {
      this.f_25496 = var1;
   }

   @Generated
   public boolean m_7598() {
      return this.f_25499;
   }

   @Generated
   public void m_7599(boolean var1) {
      this.f_25497 = var1;
   }

   @Generated
   public boolean m_7600() {
      return this.f_25498;
   }

   @Generated
   public boolean m_7601() {
      return this.f_25500;
   }

   @Generated
   public boolean m_7602() {
      return this.f_25497;
   }

   @Generated
   public float m_7603() {
      return this.f_25494;
   }

   @Generated
   public void m_7604(boolean var1) {
      this.f_25499 = var1;
   }
}
