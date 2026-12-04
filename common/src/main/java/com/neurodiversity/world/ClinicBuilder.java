package com.neurodiversity.world;

import com.neurodiversity.data.NeuroSavedData;
import com.neurodiversity.util.Texts;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerData;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.entity.npc.VillagerType;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.StandingSignBlock;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;

/** Builds a small community clinic near spawn and maintains its two staff NPCs. */
public final class ClinicBuilder {
    public static final String STAFF_TAG = "neurodiversity_staff";
    public static final String STEWARD_PREFIX = "neurodiversity_role:";
    public static final String PSYCHIATRIST = "psychiatrist";
    public static final String PHARMACIST = "pharmacist";

    private ClinicBuilder() {
    }

    public static void ensure(ServerPlayer player) {
        ServerLevel level = player.server.overworld();
        NeuroSavedData data = NeuroSavedData.get(player.server);
        if (!data.clinicBuilt()) {
            build(level, data);
        } else {
            ensureStaff(level, data);
        }
    }

    public static void rebuild(ServerPlayer player) {
        ServerLevel level = player.server.overworld();
        NeuroSavedData data = NeuroSavedData.get(player.server);
        if (data.clinicBuilt()) {
            for (Villager villager : level.getEntitiesOfClass(Villager.class,
                    new AABB(data.clinicPos()).inflate(128.0D), ClinicBuilder::isStaff)) {
                villager.discard();
            }
        }
        build(level, data);
        Texts.chat(player, "§a社区卫生中心已重建。");
    }

    private static void build(ServerLevel level, NeuroSavedData data) {
        BlockPos spawn = level.getSharedSpawnPos();
        int[][] offsets = new int[][]{
                {12, 0}, {0, 12}, {-12, 0}, {0, -12},
                {18, 18}, {-18, 18}, {18, -18}, {-18, -18},
                {28, 0}, {0, 28}, {-28, 0}, {0, -28},
                {36, 20}, {-36, 20}, {20, 36}, {-20, 36}
        };
        int centerX = spawn.getX() + 12;
        int centerZ = spawn.getZ();
        int floorY = -1;
        for (int[] offset : offsets) {
            int x = spawn.getX() + offset[0];
            int z = spawn.getZ() + offset[1];
            int maxY = Integer.MIN_VALUE;
            boolean water = false;
            for (int dx = -4; dx <= 4 && !water; dx++) {
                for (int dz = -4; dz <= 4; dz++) {
                    BlockPos pos = new BlockPos(x + dx, 0, z + dz);
                    int h = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, pos.getX(), pos.getZ());
                    BlockPos ground = new BlockPos(pos.getX(), h - 1, pos.getZ());
                    BlockState state = level.getBlockState(ground);
                    if (!state.getFluidState().isEmpty()) {
                        water = true;
                        break;
                    }
                    maxY = Math.max(maxY, h);
                }
            }
            if (!water && maxY > level.getMinBuildHeight() + 8) {
                centerX = x;
                centerZ = z;
                floorY = maxY;
                break;
            }
        }
        if (floorY < 0) {
            floorY = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, centerX, centerZ) + 1;
        }
        BlockPos center = new BlockPos(centerX, floorY, centerZ);

        // Foundation and clearing.
        for (int dx = -4; dx <= 4; dx++) {
            for (int dz = -4; dz <= 4; dz++) {
                for (int dy = -2; dy <= 5; dy++) {
                    BlockPos p = center.offset(dx, dy, dz);
                    if (dy < 0) {
                        level.setBlockAndUpdate(p, Blocks.SMOOTH_STONE.defaultBlockState());
                    } else {
                        level.setBlockAndUpdate(p, Blocks.AIR.defaultBlockState());
                    }
                }
            }
        }

        // Floor and roof.
        for (int dx = -4; dx <= 4; dx++) {
            for (int dz = -4; dz <= 4; dz++) {
                level.setBlockAndUpdate(center.offset(dx, -1, dz), Blocks.SMOOTH_QUARTZ.defaultBlockState());
                level.setBlockAndUpdate(center.offset(dx, 4, dz), Blocks.WHITE_CONCRETE.defaultBlockState());
            }
        }

        // Walls with windows.
        for (int dx = -4; dx <= 4; dx++) {
            for (int dz = -4; dz <= 4; dz++) {
                if (Math.abs(dx) != 4 && Math.abs(dz) != 4) {
                    continue;
                }
                boolean corner = Math.abs(dx) == 4 && Math.abs(dz) == 4;
                for (int dy = 0; dy <= 3; dy++) {
                    BlockPos p = center.offset(dx, dy, dz);
                    if (corner) {
                        level.setBlockAndUpdate(p, Blocks.WHITE_CONCRETE.defaultBlockState());
                    } else if (dy == 0) {
                        level.setBlockAndUpdate(p, Blocks.LIGHT_BLUE_CONCRETE.defaultBlockState());
                    } else if (dy <= 2 && Math.abs(dx) == 4 || dy <= 2 && Math.abs(dz) == 4 && Math.abs(dx) <= 2) {
                        level.setBlockAndUpdate(p, Blocks.LIGHT_BLUE_STAINED_GLASS.defaultBlockState());
                    } else {
                        level.setBlockAndUpdate(p, Blocks.WHITE_CONCRETE.defaultBlockState());
                    }
                }
            }
        }

        // Front doorway (z = -4, x = 0/1).
        for (int dx = 0; dx <= 1; dx++) {
            for (int dy = 0; dy <= 2; dy++) {
                level.setBlockAndUpdate(center.offset(dx, dy, -4), Blocks.AIR.defaultBlockState());
            }
        }

        // Warm light: sea lanterns in the roof, hanging lanterns.
        level.setBlockAndUpdate(center.offset(-2, 4, 0), Blocks.SEA_LANTERN.defaultBlockState());
        level.setBlockAndUpdate(center.offset(2, 4, 0), Blocks.SEA_LANTERN.defaultBlockState());
        level.setBlockAndUpdate(center.offset(0, 4, 2), Blocks.SEA_LANTERN.defaultBlockState());
        level.setBlockAndUpdate(center.offset(0, 4, -2), Blocks.SEA_LANTERN.defaultBlockState());

        // Simple furniture.
        level.setBlockAndUpdate(center.offset(-2, 0, 3), Blocks.BOOKSHELF.defaultBlockState());
        level.setBlockAndUpdate(center.offset(2, 0, 3), Blocks.BREWING_STAND.defaultBlockState());
        level.setBlockAndUpdate(center.offset(0, 0, 3), Blocks.CRAFTING_TABLE.defaultBlockState());
        level.setBlockAndUpdate(center.offset(-1, 0, 3), Blocks.LECTERN.defaultBlockState()
                .setValue(net.minecraft.world.level.block.LecternBlock.FACING, Direction.NORTH));
        level.setBlockAndUpdate(center.offset(1, 0, 3), Blocks.BOOKSHELF.defaultBlockState());

        placeBed(level, center.offset(-3, 0, -2), Direction.NORTH);
        placeBed(level, center.offset(3, 0, -2), Direction.NORTH);

        // Sign in front.
        BlockPos signBase = center.offset(0, -1, -6);
        level.setBlockAndUpdate(signBase, Blocks.SMOOTH_STONE.defaultBlockState());
        BlockPos signPos = center.offset(0, 0, -6);
        BlockState signState = Blocks.OAK_SIGN.defaultBlockState().setValue(StandingSignBlock.ROTATION, 0);
        level.setBlockAndUpdate(signPos, signState);
        if (level.getBlockEntity(signPos) instanceof SignBlockEntity sign) {
            sign.updateText(text -> text
                    .setMessage(0, Component.literal("社区卫生中心"))
                    .setMessage(1, Component.literal("精神科 · 药房"))
                    .setMessage(2, Component.literal("Neurodiversity"))
                    .setColor(DyeColor.BLUE), true);
            sign.setChanged();
            level.sendBlockUpdated(signPos, signState, signState, 3);
        }

        data.setClinic(center);
        data.setStaff(null, null);
        spawnStaff(level, center, data);
    }

    private static void placeBed(ServerLevel level, BlockPos foot, Direction facing) {
        BlockState footState = Blocks.WHITE_BED.defaultBlockState()
                .setValue(BedBlock.FACING, facing)
                .setValue(BedBlock.PART, BedPart.FOOT);
        BlockState headState = footState.setValue(BedBlock.PART, BedPart.HEAD);
        level.setBlockAndUpdate(foot, footState);
        level.setBlockAndUpdate(foot.relative(facing), headState);
    }

    private static void spawnStaff(ServerLevel level, BlockPos center, NeuroSavedData data) {
        spawnOne(level, center, data, PSYCHIATRIST, new BlockPos(-2, 0, 1));
        spawnOne(level, center, data, PHARMACIST, new BlockPos(2, 0, 1));
    }

    private static void ensureStaff(ServerLevel level, NeuroSavedData data) {
        if (!data.clinicBuilt()) {
            return;
        }
        BlockPos center = data.clinicPos();
        if (!level.isLoaded(center)) {
            return;
        }
        List<Villager> staff = level.getEntitiesOfClass(Villager.class,
                new AABB(center).inflate(40.0D), ClinicBuilder::isStaff);
        Set<String> roles = new HashSet<>();
        for (Villager villager : staff) {
            String role = roleOf(villager);
            if (role != null) {
                roles.add(role);
            }
        }
        if (!roles.contains(PSYCHIATRIST)) {
            spawnOne(level, center, data, PSYCHIATRIST, new BlockPos(-2, 0, 1));
        }
        if (!roles.contains(PHARMACIST)) {
            spawnOne(level, center, data, PHARMACIST, new BlockPos(2, 0, 1));
        }
    }

    private static void spawnOne(ServerLevel level, BlockPos center, NeuroSavedData data,
                                 String role, BlockPos offset) {
        Villager villager = EntityType.VILLAGER.create(level);
        if (villager == null) {
            return;
        }
        boolean doctor = PSYCHIATRIST.equals(role);
        VillagerProfession profession = doctor ? VillagerProfession.CLERIC : VillagerProfession.LIBRARIAN;
        villager.setVillagerData(new VillagerData(VillagerType.PLAINS, profession, 1));
        villager.setCustomName(Component.literal(doctor
                ? "§b精神科医师 · 林医生" : "§a药师 · 陈药师"));
        villager.setCustomNameVisible(true);
        villager.setNoAi(true);
        villager.setInvulnerable(true);
        villager.setPersistenceRequired();
        villager.setCanPickUpLoot(false);
        villager.addTag(STAFF_TAG);
        villager.addTag(STEWARD_PREFIX + role);
        BlockPos pos = center.offset(offset);
        villager.moveTo(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D, 180.0F, 0.0F);
        level.addFreshEntity(villager);
        if (doctor) {
            data.setStaff(villager.getUUID(), data.pharmacistId());
        } else {
            data.setStaff(data.doctorId(), villager.getUUID());
        }
    }

    public static boolean isStaff(Villager villager) {
        return villager.getTags().contains(STAFF_TAG);
    }

    public static String roleOf(Villager villager) {
        for (String tag : villager.getTags()) {
            if (tag.startsWith(STEWARD_PREFIX)) {
                return tag.substring(STEWARD_PREFIX.length());
            }
        }
        return null;
    }

    public static boolean isPsychiatrist(Villager villager) {
        return PSYCHIATRIST.equals(roleOf(villager));
    }

    public static boolean isPharmacist(Villager villager) {
        return PHARMACIST.equals(roleOf(villager));
    }
}
