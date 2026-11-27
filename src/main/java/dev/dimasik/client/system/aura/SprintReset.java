package dev.dimasik.client.system.aura;

/** Common contract for the Aura sprint reset strategies. */
public interface SprintReset {
   void reset();

   boolean prepareAttack(int tick, boolean sprinting, boolean wasSprinting);

   boolean isActive(int tick);

   boolean applyInput(int tick, AuraEvent2 input);
}
