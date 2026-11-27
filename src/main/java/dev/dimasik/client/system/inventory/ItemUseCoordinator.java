package dev.dimasik.client.system.inventory;

/** Serializes item shortcuts that temporarily change the selected slot or inventory. */
public final class ItemUseCoordinator {
   private static Object owner;
   private ItemUseCoordinator() {}
   public static boolean isBusy() { return owner != null; }
   public static boolean acquire(Object candidate) {
      if (owner != null && owner != candidate) return false;
      owner = candidate;
      return true;
   }
   public static void release(Object candidate) {
      if (owner == candidate) owner = null;
   }
}
