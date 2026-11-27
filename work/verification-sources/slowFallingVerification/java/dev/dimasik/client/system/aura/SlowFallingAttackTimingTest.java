package dev.dimasik.client.system.aura;

/** The original DLC movement-window regressions, run against the port. */
public final class SlowFallingAttackTimingTest {
    private static int checks;
    public static void main(String[] args) {
        SlowFallingAttackTiming timing = new SlowFallingAttackTiming();
        timing.beginMovement();
        timing.position(64.0, false, 1);
        require(!timing.openWindow(2), "A first position cannot prove descent");
        timing.beginMovement();
        timing.position(63.98, false, 2);
        require(!timing.ready(3), "Attack must wait until movement sending completes");
        timing.position(63.98, false, 2);
        require(!timing.openWindow(2), "Movement cannot trigger an attack in its own tick");
        require(timing.openWindow(3), "The real slow-falling descent opens an attack opportunity");
        require(!timing.ready(4), "An older descent expires after the first following tick");
        timing.consume();
        require(!timing.ready(3), "Shield and normal attack paths cannot both consume one descent");
        timing.beginMovement();
        timing.position(63.96, false, 2);
        require(!timing.openWindow(3), "A second callback cannot attack twice in one player tick");

        timing.beginMovement();
        timing.position(63.94, false, 3);
        require(timing.openWindow(4), "A subsequent real descent can open a new opportunity");
        timing.closeWindow();
        require(!timing.ready(4), "Later clicks must wait for their own movement completion");
        timing.beginMovement();
        require(!timing.openWindow(5), "Cancelled or absent movement cannot reuse the prior drop");
        timing.position(63.94, false, 4);
        require(!timing.openWindow(5), "Horizontal motion is not a falling critical");
        timing.beginMovement();
        timing.position(64.02, false, 5);
        require(!timing.openWindow(6), "The rising half of a jump is not a critical");
        timing.beginMovement();
        timing.position(64.0, false, 6);
        require(timing.openWindow(7), "The downward half of a jump is eligible");
        timing.groundOnly(true);
        require(!timing.ready(7), "Landing invalidates even an already-open opportunity");

        timing.reset();
        timing.beginMovement();
        timing.position(-20.0, false, 7);
        require(!timing.openWindow(8), "Respawn or correction cannot turn a teleport into descent");
        timing.beginMovement();
        timing.position(-20.02, true, 8);
        require(!timing.openWindow(9), "A grounded position never opens a critical");
        timing.beginMovement();
        timing.position(Double.NaN, false, 9);
        require(!timing.openWindow(10), "An invalid coordinate cannot open an attack");
        timing.beginMovement();
        timing.position(-21.0, false, 10);
        require(!timing.openWindow(11), "An invalid baseline must be replaced before proving descent");

        System.out.println("Slow Falling: " + checks + " checks passed.");
    }
    private static void require(boolean condition, String message) {
        checks++;
        if (!condition) throw new AssertionError(message);
    }
}
