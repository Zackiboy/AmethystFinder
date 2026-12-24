package dev.zackiboy.amethystfinder;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Defensive building helper for private worlds where the server permits it. */
public final class CombatModules {
    private static boolean surroundEnabled;
    private static long nextSurroundAction;
    private static int actionDelayTicks = 2;

    private CombatModules() {
    }

    public static boolean isSurroundEnabled() {
        return surroundEnabled;
    }

    public static void setSurroundEnabled(boolean enabled) {
        surroundEnabled = enabled;
        nextSurroundAction = 0;
    }

    public static int getActionDelayTicks() { return actionDelayTicks; }
    public static void cycleActionDelayTicks() {
        actionDelayTicks = actionDelayTicks >= 10 ? 1 : actionDelayTicks + 1;
    }

    public static void clearWorldState() {
        nextSurroundAction = 0;
    }

    public static void tick(Minecraft client) {
        if (!surroundEnabled || client.player == null || client.level == null
                || client.gameMode == null || client.screen != null || client.player.isSpectator()
                || client.player.getAbilities().invulnerable) {
            return;
        }
        long now = client.level.getGameTime();
        if (now < nextSurroundAction) {
            return;
        }
        int obsidianSlot = findHotbarSlot(client, Items.OBSIDIAN);
        if (obsidianSlot < 0) {
            return;
        }

        BlockPos feet = client.player.blockPosition();
        Direction[] directions = {Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST};
        for (Direction direction : directions) {
            BlockPos target = feet.relative(direction);
            BlockPos support = target.below();
            if (!client.level.hasChunkAt(target) || !client.level.getBlockState(target).canBeReplaced()
                    || !client.level.getBlockState(support).isFaceSturdy(
                            client.level, support, Direction.UP)) {
                continue;
            }
            int previousSlot = client.player.getInventory().getSelectedSlot();
            client.player.getInventory().setSelectedSlot(obsidianSlot);
            client.gameMode.useItemOn(client.player, InteractionHand.MAIN_HAND, topFace(support));
            client.player.swing(InteractionHand.MAIN_HAND);
            client.player.getInventory().setSelectedSlot(previousSlot);
            nextSurroundAction = now + actionDelayTicks;
            return;
        }
    }

    private static BlockHitResult topFace(BlockPos support) {
        return new BlockHitResult(Vec3.atCenterOf(support).add(0.0, 0.5, 0.0),
                Direction.UP, support, false);
    }

    private static int findHotbarSlot(Minecraft client, Item item) {
        for (int slot = 0; slot < 9; slot++) {
            if (client.player.getInventory().getItem(slot).is(item)) {
                return slot;
            }
        }
        return -1;
    }
}
