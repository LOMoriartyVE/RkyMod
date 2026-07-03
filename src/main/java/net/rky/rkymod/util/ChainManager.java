package net.rky.rkymod.util;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.decoration.DisplayEntity.BlockDisplayEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.world.World;
import net.rky.rkymod.block.ModBlocks;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

public class ChainManager {
    private static final List<ChainSequence> activeSequences = new CopyOnWriteArrayList<>();

    public static class ChainSequence {
        public final List<LivingEntity> mobs;
        public final List<List<BlockDisplayEntity>> links;
        public int ticksLeft;

        public ChainSequence(List<LivingEntity> mobs, List<List<BlockDisplayEntity>> links, int ticksLeft) {
            this.mobs = new CopyOnWriteArrayList<>(mobs);
            this.links = new CopyOnWriteArrayList<>(links);
            this.ticksLeft = ticksLeft;
        }
    }

    private static void setDisplayBlockState(BlockDisplayEntity display, net.minecraft.block.BlockState state) {
        try {
            for (java.lang.reflect.Method method : BlockDisplayEntity.class.getDeclaredMethods()) {
                if (method.getParameterCount() == 1 && method.getParameterTypes()[0] == net.minecraft.block.BlockState.class && method.getReturnType() == void.class) {
                    method.setAccessible(true);
                    method.invoke(display, state);
                    return;
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private static net.minecraft.entity.data.TrackedData<org.joml.Vector3f> scaleTrackedData = null;

    @SuppressWarnings("unchecked")
    private static net.minecraft.entity.data.TrackedData<org.joml.Vector3f> getScaleTrackedData() {
        if (scaleTrackedData == null) {
            try {
                int vector3fCount = 0;
                for (java.lang.reflect.Field field : net.minecraft.entity.decoration.DisplayEntity.class.getDeclaredFields()) {
                    if (field.getType() == net.minecraft.entity.data.TrackedData.class) {
                        java.lang.reflect.Type genericType = field.getGenericType();
                        if (genericType.toString().contains("org.joml.Vector3f")) {
                            vector3fCount++;
                            if (vector3fCount == 2) { // The second Vector3f TrackedData is SCALE
                                field.setAccessible(true);
                                scaleTrackedData = (net.minecraft.entity.data.TrackedData<org.joml.Vector3f>) field.get(null);
                                break;
                            }
                        }
                    }
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        return scaleTrackedData;
    }

    public static List<BlockDisplayEntity> createLinkEntities(ServerWorld world, LivingEntity mob1, LivingEntity mob2) {
        List<BlockDisplayEntity> list = new ArrayList<>();
        double dx = mob2.getX() - mob1.getX();
        double dy = (mob2.getY() + mob2.getStandingEyeHeight() / 2.0) - (mob1.getY() + mob1.getStandingEyeHeight() / 2.0);
        double dz = mob2.getZ() - mob1.getZ();
        double distance = Math.sqrt(dx * dx + dy * dy + dz * dz);

        // A single chain element model scaled by 0.40 has a smaller visual step (around 0.22 blocks)
        double step = 0.22; 
        int count = (int) (distance / step);
        if (count < 1) count = 1;

        // Calculate Yaw and Pitch to align with the vector from mob1 to mob2
        float yaw = (float) Math.toDegrees(Math.atan2(-dx, dz)) + 90.0f; // offset by 90 to align with model X-axis
        float pitch = (float) Math.toDegrees(Math.atan2(-dy, Math.sqrt(dx * dx + dz * dz)));

        net.minecraft.entity.data.TrackedData<org.joml.Vector3f> scaleData = getScaleTrackedData();

        for (int i = 0; i < count; i++) {
            double ratio = (double) i / count;
            double px = mob1.getX() + dx * ratio;
            double py = (mob1.getY() + mob1.getStandingEyeHeight() / 2.0) + dy * ratio - 0.1;
            double pz = mob1.getZ() + dz * ratio;

            BlockDisplayEntity display = new BlockDisplayEntity(EntityType.BLOCK_DISPLAY, world);
            setDisplayBlockState(display, ModBlocks.JAILORS_CHAIN.getDefaultState());
            display.setPosition(px, py, pz);
            display.setYaw(yaw);
            display.setPitch(pitch);
            display.prevYaw = yaw;
            display.prevPitch = pitch;

            if (scaleData != null) {
                // Made visual size smaller (0.4f instead of 0.55f)
                display.getDataTracker().set(scaleData, new org.joml.Vector3f(0.40f, 0.40f, 0.40f));
            }

            world.spawnEntity(display);
            list.add(display);
        }
        return list;
    }

    public static void spawnChainSequence(World world, List<LivingEntity> chainedMobs, int durationTicks) {
        if (!(world instanceof ServerWorld serverWorld)) return;
        if (chainedMobs.size() < 2) return;

        List<List<BlockDisplayEntity>> links = new ArrayList<>();
        for (int i = 1; i < chainedMobs.size(); i++) {
            links.add(createLinkEntities(serverWorld, chainedMobs.get(i - 1), chainedMobs.get(i)));
        }

        activeSequences.add(new ChainSequence(chainedMobs, links, durationTicks));
    }

    public static void tick() {
        for (ChainSequence seq : activeSequences) {
            seq.ticksLeft--;

            boolean middleMobDied = false;
            int deadIdx = -1;

            for (int i = 0; i < seq.mobs.size(); i++) {
                LivingEntity mob = seq.mobs.get(i);
                if (mob == null || !mob.isAlive()) {
                    deadIdx = i;
                    break;
                }
            }

            if (deadIdx != -1) {
                if (deadIdx == 0) {
                    // Start of chain died. Discard first link
                    if (!seq.links.isEmpty()) {
                        for (BlockDisplayEntity entity : seq.links.remove(0)) {
                            entity.discard();
                        }
                    }
                    seq.mobs.remove(0);
                } else if (deadIdx == seq.mobs.size() - 1) {
                    // End of chain died. Discard last link
                    if (!seq.links.isEmpty()) {
                        for (BlockDisplayEntity entity : seq.links.remove(seq.links.size() - 1)) {
                            entity.discard();
                        }
                    }
                    seq.mobs.remove(seq.mobs.size() - 1);
                } else {
                    // Middle mob died! Destroy entire chain
                    middleMobDied = true;
                }
            }

            if (seq.ticksLeft <= 0 || middleMobDied || seq.mobs.size() < 2) {
                // Clean up all display entities
                for (List<BlockDisplayEntity> link : seq.links) {
                    for (BlockDisplayEntity entity : link) {
                        entity.discard();
                    }
                }

                // If a middle mob died, unstun all remaining mobs
                if (middleMobDied) {
                    for (LivingEntity mob : seq.mobs) {
                        if (mob != null) {
                            StunManager.unstun(mob);
                        }
                    }
                }

                activeSequences.remove(seq);
            }
        }
    }
}
