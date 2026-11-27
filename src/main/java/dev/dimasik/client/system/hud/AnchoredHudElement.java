package dev.dimasik.client.system.hud;

public final class AnchoredHudElement extends HudElement {
   public AnchoredHudElement(String name) {
      super(name, 0.0F, 0.0F, 0.0F, 0.0F);
   }

   public void setPanelBounds(float x, float y, float width, float height, float anchorX, float anchorY) {
      float scale = KillCardsUtils.m_8354();
      this.m_3997(anchorX + (x - anchorX) * scale);
      this.m_4008(anchorY + (y - anchorY) * scale);
      this.m_4012(width * scale);
      this.m_4007(height * scale);
   }

   public void clearBounds() {
      this.m_4012(0.0F);
      this.m_4007(0.0F);
   }

   @Override
   public float m_1757() {
      return this.m_4009();
   }

   @Override
   public float m_1758() {
      return this.m_4010();
   }

   @Override
   public boolean isDraggable() {
      return false;
   }

   @Override
   public float m_3993() {
      return this.m_3999();
   }
}
