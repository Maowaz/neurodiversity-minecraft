package com.neurodiversity.core;

import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

import java.util.UUID;

/** Non-persistent timing and cooldown state. */
public final class RuntimeState {
    public final UUID playerId;
    public long nextAttention;
    public long nextHyperactivity;
    public long nextStim;
    public long nextSocialHint;
    public long nextThunderCheck;
    public long pendingTradeClose = -1;
    public long pendingSelectionAt = -1;
    public long socialLockoutUntil;
    public long lastGreeting;
    public long lastInterestReward;
    public long lastTextureRecoil;
    public long lastAvoidance;
    public long lastRoutineStress;
    public long lastOverload;
    public long lastItemLoss;
    public long lastCarelessWear;
    public long openContainerTicks;
    public int distractionTicks;
    public int distractionStepCooldown;
    public float distractionYaw;
    public float distractionPitch;
    public int villagerFailures;
    public double socialLoad;
    public boolean wasSleeping;
    public boolean wasRaining;
    public boolean selectionReminderSent;
    public long lastDay = -1;
    public long lastCourseEndNotified = -1;
    public ResourceKey<Level> lastDimension;

    public RuntimeState(UUID playerId) {
        this.playerId = playerId;
    }
}
