package dev.dimasik.client.module.autobuy;

/** Bounded handoff from a purchase click to a server-synchronized inventory. */
public final class PurchaseHandoff {
    public enum Action { WAIT, CLOSE_CONTAINER, COLLECT, EXPIRED }
    private final long started;
    private boolean confirmed;
    private boolean closeRequested;

    public PurchaseHandoff(long started) { this.started = started; }
    public void confirm() { confirmed = true; }
    public boolean confirmed() { return confirmed; }

    public Action next(long now, boolean acquired, boolean purchaseContainerOpen) {
        // The inventory delta is independent evidence when the server changes its chat wording.
        if (acquired && now - started >= 150L) return Action.COLLECT;
        if (now - started >= 8000L) return Action.EXPIRED;
        // Closing must precede waiting for the final inventory update, not depend on it.
        if (confirmed && purchaseContainerOpen && !closeRequested) {
            closeRequested = true;
            return Action.CLOSE_CONTAINER;
        }
        return Action.WAIT;
    }
}
