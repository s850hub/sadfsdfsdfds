package ru.easymine;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.block.BlockState;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.registry.tag.ItemTags;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Queue;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class EasyMineMod implements ModInitializer {
    private static final int MAX_BATCH = 128;
    private static final int MAX_SCANNED = 2048;
    private static final int VEIN_RADIUS = 6;
    private static final int TREE_RADIUS = 8;

    private static final ConcurrentHashMap<UUID, Long> LAST_REQUEST = new ConcurrentHashMap<>();

    @Override
    public void onInitialize() {
        EasyMineConfig.load();

        PayloadTypeRegistry.playC2S().register(
                MineRequestPayload.ID,
                MineRequestPayload.CODEC
        );

        ServerPlayNetworking.registerGlobalReceiver(
                MineRequestPayload.ID,
                (payload, context) -> handleRequest(context.player(), payload)
        );
    }

    private static void handleRequest(ServerPlayerEntity player, MineRequestPayload payload) {
        long now = System.currentTimeMillis();
        Long previous = LAST_REQUEST.put(player.getUuid(), now);
        if (previous != null && now - previous < 150) {
            return;
        }

        if (player.isSpectator()) return;

        ServerWorld world = player.getEntityWorld();
        BlockPos origin = payload.origin().toImmutable();

        // The clicked block must be a normal in-reach target.
        if (!player.canInteractWithBlockAt(origin, 0.0)) {
            return;
        }

        BlockState originState = world.getBlockState(origin);
        if (originState.isAir() || originState.getHardness(world, origin) < 0.0f) {
            return;
        }

        MiningMode mode = MiningMode.fromId(payload.mode());
        int width = MathHelper.clamp(payload.width(), 1, 5);
        int height = MathHelper.clamp(payload.height(), 1, 5);

        // Tree harvesting is automatic: it activates only when the player
        // is holding an axe and the clicked block is a log.
        boolean axeOnLog = player.getMainHandStack().isIn(ItemTags.AXES)
                && originState.isIn(BlockTags.LOGS);

        List<BlockPos> targets;
        if (axeOnLog) {
            targets = collectTree(world, origin);
        } else {
            targets = switch (mode) {
                case SINGLE -> List.of(origin);
                case AREA -> collectArea(world, origin, width, height);
                case SAME_BLOCKS -> collectSameBlocks(world, origin);
            };
        }

        ItemStack startingStack = player.getMainHandStack().copy();
        Item startingItem = startingStack.isEmpty() ? null : startingStack.getItem();
        boolean durabilityTool = !startingStack.isEmpty() && startingStack.isDamageable();

        int broken = 0;
        for (BlockPos pos : targets) {
            if (broken >= MAX_BATCH) break;

            if (durabilityTool) {
                ItemStack current = player.getMainHandStack();
                if (current.isEmpty() || current.getItem() != startingItem) {
                    break;
                }
            }

            BlockState state = world.getBlockState(pos);
            if (state.isAir() || state.getHardness(world, pos) < 0.0f) continue;

            // Uses vanilla server-side breaking: permissions, events, drops and tool wear.
            if (player.interactionManager.tryBreakBlock(pos)) {
                broken++;
            }
        }

        if (broken > 0) {
            player.sendMessage(Text.translatable("message.easymine.broken", broken), true);
        } else {
            player.sendMessage(Text.translatable("message.easymine.nothing_broken"), true);
        }
    }

    private static List<BlockPos> collectArea(
            ServerWorld world, BlockPos origin, int width, int height
    ) {
        List<BlockPos> result = new ArrayList<>();
        Set<BlockPos> added = new HashSet<>();
        addIfBreakable(world, origin, result, added);

        int left = (width - 1) / 2;
        int right = width / 2;
        int front = (height - 1) / 2;
        int back = height / 2;

        for (int x = -left; x <= right; x++) {
            for (int z = -front; z <= back; z++) {
                if (x == 0 && z == 0) continue;
                addIfBreakable(world, origin.add(x, 0, z), result, added);
            }
        }
        return result;
    }

    private static List<BlockPos> collectSameBlocks(ServerWorld world, BlockPos origin) {
        List<BlockPos> result = new ArrayList<>();
        Queue<BlockPos> queue = new ArrayDeque<>();
        Set<BlockPos> seen = new HashSet<>();
        var targetBlock = world.getBlockState(origin).getBlock();

        queue.add(origin);
        seen.add(origin);

        while (!queue.isEmpty() && seen.size() < MAX_SCANNED && result.size() < MAX_BATCH) {
            BlockPos pos = queue.remove();
            BlockState state = world.getBlockState(pos);

            if (state.getBlock() != targetBlock
                    || !withinRadius(origin, pos, VEIN_RADIUS)) {
                continue;
            }

            addIfBreakable(world, pos, result, new HashSet<>());

            for (Direction direction : Direction.values()) {
                BlockPos next = pos.offset(direction);
                if (seen.add(next)) queue.add(next);
            }
        }

        return result;
    }

    private static List<BlockPos> collectTree(ServerWorld world, BlockPos origin) {
        List<BlockPos> result = new ArrayList<>();
        Queue<BlockPos> queue = new ArrayDeque<>();
        Set<BlockPos> seen = new HashSet<>();
        queue.add(origin);
        seen.add(origin);

        while (!queue.isEmpty() && seen.size() < MAX_SCANNED && result.size() < MAX_BATCH) {
            BlockPos pos = queue.remove();
            if (!withinRadius(origin, pos, TREE_RADIUS)) continue;

            BlockState state = world.getBlockState(pos);
            boolean log = state.isIn(BlockTags.LOGS);
            boolean leaves = state.isIn(BlockTags.LEAVES);
            if (!log && !leaves) continue;

            addIfBreakable(world, pos, result, new HashSet<>());

            // 26-neighbour scan also connects diagonal branches and leaf blocks.
            for (int dx = -1; dx <= 1; dx++) {
                for (int dy = -1; dy <= 1; dy++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        if (dx == 0 && dy == 0 && dz == 0) continue;
                        BlockPos next = pos.add(dx, dy, dz);
                        if (seen.add(next)) queue.add(next);
                    }
                }
            }
        }

        return result;
    }

    private static void addIfBreakable(
            ServerWorld world,
            BlockPos pos,
            List<BlockPos> result,
            Set<BlockPos> added
    ) {
        if (result.size() >= MAX_BATCH || !added.add(pos)) return;

        BlockState state = world.getBlockState(pos);
        if (!state.isAir() && state.getHardness(world, pos) >= 0.0f) {
            result.add(pos.toImmutable());
        }
    }

    private static boolean withinRadius(BlockPos origin, BlockPos pos, int radius) {
        long dx = (long) origin.getX() - pos.getX();
        long dy = (long) origin.getY() - pos.getY();
        long dz = (long) origin.getZ() - pos.getZ();
        return dx * dx + dy * dy + dz * dz <= (long) radius * radius;
    }
}
