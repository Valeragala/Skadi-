package dev.dimasik.client.system.hud;

/**
 * A HUD widget that is normally pinned to a spot computed every frame (e.g. above the hotbar). In free mode it behaves like
 * a regular element instead: it can be dragged and its position is saved with the HUD layout.
 */
public final class AnchoredHudElement extends HudElement {
   private boolean free;
   private float freeX = Float.NaN;
   private float freeY = Float.NaN;

   public AnchoredHudElement(String name) {
      super(name, 0.0F, 0.0F, 0.0F, 0.0F);
   }

   public void setPanelBounds(float x, float y, float width, float height, float anchorX, float anchorY) {
      float scale = KillCardsUtils.m_8354();
      // Bypass the overrides below: these are computed positions, not the user's chosen one.
      super.m_3997(anchorX + (x - anchorX) * scale);
      super.m_4008(anchorY + (y - anchorY) * scale);
      this.m_4012(width * scale);
      this.m_4007(height * scale);
   }

   public void clearBounds() {
      this.m_4012(0.0F);
      this.m_4007(0.0F);
   }

   /** Switches between the pinned layout and a free, draggable one. */
   public void setFree(boolean free) {
      this.free = free;
   }

   /**
    * Places the widget at its saved free position (seeded with the given top-left the first time) and returns nothing; read
    * the position back with {@link #m_3998()} / {@link #m_3999()}. Sizes are unscaled, like regular elements.
    */
   public void placeFree(float defaultX, float defaultY, float width, float height) {
      if (Float.isNaN(this.freeX) || Float.isNaN(this.freeY)) {
         this.freeX = defaultX;
         this.freeY = defaultY;
      }
      this.setPanelBounds(this.freeX, this.freeY, width, height, this.freeX, this.freeY);
   }

   @Override
   public void m_3997(float x) {
      super.m_3997(x);
      this.freeX = x;
   }

   @Override
   public void m_4008(float y) {
      super.m_4008(y);
      this.freeY = y;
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
      return this.free;
   }

   @Override
   public boolean persistsPosition() {
      return true;
   }

   @Override
   public boolean hasPersistedPosition() {
      return !Float.isNaN(this.freeX) && !Float.isNaN(this.freeY);
   }

   @Override
   public float persistedX() {
      return this.freeX;
   }

   @Override
   public float persistedY() {
      return this.freeY;
   }

   @Override
   public float m_3993() {
      return this.m_3999();
   }
}
