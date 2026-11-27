package wardenbaritone.utils;

import java.util.concurrent.ThreadLocalRandom;
import java.util.random.RandomGenerator;

/** Short, coherent walking actions, advanced only while ordinary travel is possible. */
final class WalkingVariation {
    record Step(boolean pause, boolean walk, boolean jump, boolean swing) {
        static final Step NONE = new Step(false, false, false, false);
    }

    private final RandomGenerator random;
    private int pauseIn;
    private int walkIn;
    private int pauseLeft;
    private int walkLeft;
    private int jumpIn;
    private int swingIn;
    private boolean scheduled;

    WalkingVariation() {
        this(ThreadLocalRandom.current());
    }

    WalkingVariation(RandomGenerator random) {
        this.random = random;
    }

    Step tick(boolean eligible, boolean grounded) {
        if (!eligible) {
            scheduled = false;
            pauseLeft = walkLeft = 0;
            return Step.NONE;
        }
        if (!scheduled) {
            pauseIn = random.nextInt(24, 51);
            walkIn = random.nextInt(30, 66);
            jumpIn = random.nextInt(2, 9);
            swingIn = random.nextInt(1, 5);
            scheduled = true;
        }
        if (--pauseIn <= 0 && grounded) {
            pauseLeft = random.nextInt(2, 9);
            pauseIn = random.nextInt(25, 66);
        }
        if (--walkIn <= 0) {
            walkLeft = random.nextInt(6, 18);
            walkIn = random.nextInt(35, 81);
        }
        boolean pause = pauseLeft > 0 && grounded;
        boolean walk = walkLeft > 0;
        boolean jump = --jumpIn <= 0 && grounded && !pause;
        boolean swing = --swingIn <= 0;
        if (jump) jumpIn = random.nextInt(10, 17);
        if (swing) swingIn = random.nextInt(5, 9);
        if (pauseLeft > 0) pauseLeft--;
        if (walkLeft > 0) walkLeft--;
        return new Step(pause, walk || pause, jump, swing);
    }
}
