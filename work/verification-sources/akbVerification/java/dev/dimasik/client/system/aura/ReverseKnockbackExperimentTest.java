package dev.dimasik.client.system.aura;

public final class ReverseKnockbackExperimentTest {
    private static int checks;

    public static void main(String[] args) {
        Object session = new Object();
        Object target = new Object();
        ReverseKnockbackExperiment experiment = new ReverseKnockbackExperiment();

        require(ReverseKnockbackExperiment.supportsAddress("MC.ReallyWorld.Me:25565"), "Server address with port is accepted");
        require(!ReverseKnockbackExperiment.supportsAddress("mc.reallyworld.me.example.com"), "Other hosts are rejected");
        require(Float.isNaN(ReverseKnockbackExperiment.pullYaw(0, 0)), "A target at the same position has no direction");
        float yaw = ReverseKnockbackExperiment.pullYaw(0, 1);
        require(ReverseKnockbackExperiment.isPullAligned(yaw, 0, 1), "Reverse yaw is aligned");
        require(!ReverseKnockbackExperiment.isPullAligned(yaw + 21, 0, 1), "A large yaw error is rejected");

        require(experiment.route(true, true, true, session, target, 10) == ReverseKnockbackExperiment.AttackRoute.WAIT, "Preparation waits for movement");
        require(experiment.route(true, true, true, session, target, 12) == ReverseKnockbackExperiment.AttackRoute.NORMAL, "An unavailable experiment falls back to normal attack");
        experiment.normalAttackCompleted();
        require(experiment.prepare(session, target, 20, yaw), "Preparation succeeds");
        require(!experiment.canAttack(session, target, 21), "Attack requires a movement update");
        experiment.movementSent(session, target, 20, yaw);
        require(!experiment.canAttack(session, target, 20), "Attack cannot occur in the preparation tick");
        require(!experiment.canAttack(session, new Object(), 21), "Another target cannot consume the attack");
        require(experiment.route(true, true, true, session, target, 21) == ReverseKnockbackExperiment.AttackRoute.REVERSE, "The following tick opens the attack window");

        final class Access implements ReverseKnockbackExperiment.AttackAccess {
            float yaw = 42;
            boolean sprint;
            boolean attacked;
            public float localYaw() { return yaw; }
            public void localYaw(float value) { yaw = value; }
            public void sprint(boolean value) { sprint = value; }
            public void attack() {
                require(sprint && yaw == experiment.yaw(), "Attack uses reverse yaw and sprint");
                attacked = true;
            }
        }
        Access access = new Access();
        require(experiment.attack(session, target, 21, access), "Attack is executed once");
        require(access.attacked && access.yaw == 42 && !access.sprint, "Local state is restored after attack");
        require(!experiment.attack(session, target, 21, access), "Attack window cannot be reused");
        experiment.movementSent(session, target, 21, 42);
        require(!experiment.isPending(), "Return movement clears the experiment");

        require(experiment.prepare(session, target, 30, yaw), "A new experiment can be prepared");
        experiment.movementSent(session, target, 30, yaw + 1);
        require(!experiment.isPending(), "Incorrect movement yaw cancels preparation");
        System.out.println("Reverse knockback: " + checks + " checks passed.");
    }

    private static void require(boolean condition, String message) {
        checks++;
        if (!condition) throw new AssertionError(message);
    }
}
