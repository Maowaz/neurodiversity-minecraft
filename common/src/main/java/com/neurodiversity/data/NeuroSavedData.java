package com.neurodiversity.data;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.saveddata.SavedData;

/** World-scoped data for all players and the community clinic. */
public final class NeuroSavedData extends SavedData {
    public static final String NAME = "neurodiversity";

    private final Map<UUID, PlayerProfile> players = new HashMap<>();
    private boolean clinicBuilt;
    private BlockPos clinicPos = BlockPos.ZERO;
    private UUID doctorId;
    private UUID pharmacistId;

    public static NeuroSavedData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(
                NeuroSavedData::load, NeuroSavedData::new, NAME);
    }

    public PlayerProfile profile(ServerPlayer player) {
        return players.computeIfAbsent(player.getUUID(), id -> {
            setDirty();
            return new PlayerProfile();
        });
    }

    public Map<UUID, PlayerProfile> allProfiles() {
        return players;
    }

    public boolean clinicBuilt() {
        return clinicBuilt;
    }

    public BlockPos clinicPos() {
        return clinicPos;
    }

    public void setClinic(BlockPos pos) {
        clinicBuilt = true;
        clinicPos = pos.immutable();
        setDirty();
    }

    public UUID doctorId() {
        return doctorId;
    }

    public UUID pharmacistId() {
        return pharmacistId;
    }

    public void setStaff(UUID doctor, UUID pharmacist) {
        doctorId = doctor;
        pharmacistId = pharmacist;
        setDirty();
    }

    public void saveProfile(ServerPlayer player) {
        players.put(player.getUUID(), players.getOrDefault(player.getUUID(), new PlayerProfile()));
        setDirty();
    }

    public void mark() {
        setDirty();
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        tag.putBoolean("clinicBuilt", clinicBuilt);
        tag.putLong("clinicX", clinicPos.getX());
        tag.putLong("clinicY", clinicPos.getY());
        tag.putLong("clinicZ", clinicPos.getZ());
        if (doctorId != null) {
            tag.putUUID("doctorId", doctorId);
        }
        if (pharmacistId != null) {
            tag.putUUID("pharmacistId", pharmacistId);
        }
        ListTag list = new ListTag();
        for (Map.Entry<UUID, PlayerProfile> entry : players.entrySet()) {
            CompoundTag playerTag = new CompoundTag();
            playerTag.putUUID("uuid", entry.getKey());
            playerTag.put("profile", entry.getValue().save());
            list.add(playerTag);
        }
        tag.put("players", list);
        return tag;
    }

    public static NeuroSavedData load(CompoundTag tag) {
        NeuroSavedData data = new NeuroSavedData();
        data.clinicBuilt = tag.getBoolean("clinicBuilt");
        data.clinicPos = new BlockPos(
                (int) tag.getLong("clinicX"), (int) tag.getLong("clinicY"), (int) tag.getLong("clinicZ"));
        if (tag.hasUUID("doctorId")) {
            data.doctorId = tag.getUUID("doctorId");
        }
        if (tag.hasUUID("pharmacistId")) {
            data.pharmacistId = tag.getUUID("pharmacistId");
        }
        ListTag list = tag.getList("players", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag playerTag = list.getCompound(i);
            UUID id = playerTag.getUUID("uuid");
            data.players.put(id, PlayerProfile.load(playerTag.getCompound("profile")));
        }
        return data;
    }
}
