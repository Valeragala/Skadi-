package dev.dimasik.client.system.movement;

import dev.dimasik.client.system.event.CancellableEvent;
import dev.dimasik.client.system.event.ClientEvent;

/**
 * Fired from LocalPlayer#modifyInput around the item-use speed multiplier.
 *
 * <p>The multiplier vanilla is about to apply comes straight from the used item's
 * {@code minecraft:use_effects} metadata, so it is handed to the listeners: a mode can either
 * cancel the slowdown completely ({@link #m_1582(boolean)}) or replace the multiplier with its
 * own value ({@link #setMultiplier(float)}), which is what the Metadata mode uses to only
 * partially remove the slowdown.
 */
public class NoSlowEvent extends CancellableEvent implements ClientEvent {
   private final float original;
   private float multiplier = 1.0F;

   public NoSlowEvent() {
      this(1.0F);
   }

   public NoSlowEvent(float original) {
      this.original = original;
   }

   /** The multiplier vanilla would use, i.e. the {@code speedMultiplier} of the item metadata. */
   public float getOriginal() {
      return this.original;
   }

   public float getMultiplier() {
      return this.multiplier;
   }

   /** Replaces the vanilla multiplier; implies cancelling the vanilla slowdown. */
   public void setMultiplier(float value) {
      this.multiplier = value;
      this.m_1582(true);
   }

   /** Value the mixin feeds back into vanilla. */
   public float resolveMultiplier() {
      return this.m_1581() ? this.multiplier : this.original;
   }
}
