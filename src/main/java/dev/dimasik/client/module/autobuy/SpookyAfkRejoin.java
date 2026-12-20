package dev.dimasik.client.module.autobuy;

import java.util.regex.Pattern;
import net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.Items;
import net.minecraft.world.scores.DisplaySlot;

final class SpookyAfkRejoin {
    private static final Pattern ANARCHY_NUMBER = Pattern.compile("анархия\\s*[-–—]\\s*(\\d{3})(?!\\d)");
    private static final long TIMEOUT_MS = 30_000L;
    private static final long MENU_DELAY_MS = 400L;
    private static final long COMPASS_RETRY_MS = 1500L;
    private static final long HUB_RETRY_MS = 1500L;
    private static final long WAKE_DELAY_MS = 700L;

    enum Result { WAITING, JOINED, FAILED }
    private enum Stage { HUB, MODE, GROUP, SERVER, JOINING }

    private Stage stage;
    private Object connection;
    private int target;
    private int group;
    private long deadline;
    private long nextActionAt;
    private AbstractContainerMenu clickedMenu;
    private int clickedStateId;
    private boolean woken;

    boolean isRunning() {
        return stage != null;
    }

    boolean start(AuctionSession session, long now) {
        if (session.player() == null || session.connection() == null) return false;
        int number = currentAnarchy(session);
        int groupSize = groupSize(number);
        if (groupSize == 0) return false;

        target = number;
        group = groupSize;
        connection = session.connection();
        deadline = now + TIMEOUT_MS;
        nextActionAt = now;
        woken = false;
        stage = Stage.HUB;
        return true;
    }

    /** /hub was rejected (cooldown or still AFK): wake the player again and resend it. */
    void retryHub(long now) {
        if (stage != Stage.MODE && stage != Stage.HUB) return;
        stage = Stage.HUB;
        woken = false;
        nextActionAt = Math.max(nextActionAt, now + HUB_RETRY_MS);
        deadline = Math.max(deadline, now + TIMEOUT_MS);
    }

    Result tick(AuctionSession session, AutoBuy owner, long now) {
        if (!session.connected() || now >= deadline) return finish(Result.FAILED);
        if (session.player() == null || session.level() == null || !session.canInteract() || now < nextActionAt) {
            return Result.WAITING;
        }
        if (session.connection() != connection) return finish(Result.FAILED);

        int current = currentAnarchy(session);
        if (stage == Stage.HUB) {
            long readyAt = owner.spookyCommandReadyAt();
            if (now < readyAt) {
                deadline = Math.max(deadline, readyAt + TIMEOUT_MS);
                nextActionAt = readyAt;
                return Result.WAITING;
            }
            if (current >= 0 && current != target) return finish(Result.FAILED);
            if (current == target) {
                if (session.container() != null) session.closeContainer();
                if (!woken) {
                    // The server blocks commands while AFK; a single jump clears it.
                    wakeUp(session);
                    woken = true;
                    nextActionAt = now + WAKE_DELAY_MS;
                    return Result.WAITING;
                }
                if (!owner.sendAuctionCommand("hub", now)) return Result.WAITING;
            }
            stage = Stage.MODE;
            nextActionAt = now + MENU_DELAY_MS;
            return Result.WAITING;
        }
        if (stage == Stage.JOINING) {
            if (current < 0) return Result.WAITING;
            return finish(current == target ? Result.JOINED : Result.FAILED);
        }
        if (current >= 0) return Result.WAITING;

        var screen = session.container();
        if (screen == null && stage == Stage.MODE) {
            useCompass(session);
            nextActionAt = now + COMPASS_RETRY_MS;
        } else if (screen != null) {
            var menu = screen.menu();
            if (menu != session.player().containerMenu || !menu.getCarried().isEmpty()
                || (menu == clickedMenu && menu.getStateId() == clickedStateId)) return Result.WAITING;

            int slot = findButton(menu);
            if (slot >= 0) {
                clickedMenu = menu;
                clickedStateId = menu.getStateId();
                stage = switch (stage) {
                    case MODE -> Stage.GROUP;
                    case GROUP -> Stage.SERVER;
                    case SERVER -> Stage.JOINING;
                    case HUB, JOINING -> stage;
                };
                nextActionAt = now + MENU_DELAY_MS;
                session.click(menu.containerId, slot, 0, ContainerInput.PICKUP);
            }
        }
        return Result.WAITING;
    }

    void reset() {
        stage = null;
        woken = false;
        connection = null;
        clickedMenu = null;
    }

    private Result finish(Result result) {
        reset();
        return result;
    }

    private int findButton(AbstractContainerMenu menu) {
        int countMatch = -1;
        int menuSlots = menu.slots.size() - 36;
        for (int slot = 0; slot < menuSlots; slot++) {
            var stack = menu.getSlot(slot).getItem();
            if (stage == Stage.MODE && stack.is(Items.RESPAWN_ANCHOR)) {
                String name = AutoSellRules.clean(stack.getHoverName().getString());
                if (name.contains("анархия") && name.contains("1.21.11")) return slot;
            } else if (stage == Stage.GROUP && stack.is(Items.TOTEM_OF_UNDYING) && stack.getCount() == group) {
                return slot;
            } else if (stage == Stage.SERVER && stack.is(Items.CHEST_MINECART)) {
                int number = anarchyNumber(stack.getHoverName().getString());
                if (number == target) return slot;
                if (number < 0 && stack.getCount() == target % 100) countMatch = slot;
            }
        }
        return countMatch;
    }

    private static void wakeUp(AuctionSession session) {
        var player = session.player();
        if (player != null && player.onGround()) player.jumpFromGround();
    }

    private static void useCompass(AuctionSession session) {
        var inventory = session.player().getInventory();
        for (int slot = 0; slot < 9; slot++) {
            if (inventory.getItem(slot).is(Items.COMPASS)) {
                inventory.setSelectedSlot(slot);
                // The hub can reset the held slot while the client keeps its previous selection.
                session.send(new ServerboundSetCarriedItemPacket(slot));
                session.useMainHand();
                return;
            }
        }
    }

    private static int currentAnarchy(AuctionSession session) {
        if (session.level() == null) return -1;
        var sidebar = session.level().getScoreboard().getDisplayObjective(DisplaySlot.SIDEBAR);
        return sidebar == null ? -1 : anarchyNumber(sidebar.getDisplayName().getString());
    }

    private static int anarchyNumber(String text) {
        var match = ANARCHY_NUMBER.matcher(AutoSellRules.clean(text));
        return match.find() ? Integer.parseInt(match.group(1)) : -1;
    }

    private static int groupSize(int number) {
        if (number < 101 || number % 100 == 0) return 0;
        int hundreds = number / 100;
        if (hundreds == 9) return 10; // The hub uses ten totems for the 900s group.
        return hundreds <= 5 ? hundreds : 0;
    }
}
