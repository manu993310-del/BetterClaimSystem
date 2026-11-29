package com.better.claimsystem;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public class ClaimData {

    private final String worldName;
    private final int chunkX;
    private final int chunkZ;
    private final UUID owner;
    private String ownerName;

    private final Set<UUID> trusted = new HashSet<>();
    private final Map<UUID, String> trustedNames = new HashMap<>();

    private boolean build;
    private boolean containers;
    private boolean interact;
    private boolean pvp;
    private boolean explosions;
    private boolean mobGriefing;

    public ClaimData(String worldName, int chunkX, int chunkZ, UUID owner, String ownerName,
                     boolean build, boolean containers, boolean interact,
                     boolean pvp, boolean explosions, boolean mobGriefing) {
        this.worldName = worldName;
        this.chunkX = chunkX;
        this.chunkZ = chunkZ;
        this.owner = owner;
        this.ownerName = ownerName;
        this.build = build;
        this.containers = containers;
        this.interact = interact;
        this.pvp = pvp;
        this.explosions = explosions;
        this.mobGriefing = mobGriefing;
    }

    public String getKey() {
        return worldName + ":" + chunkX + ":" + chunkZ;
    }

    public String getWorldName() {
        return worldName;
    }

    public int getChunkX() {
        return chunkX;
    }

    public int getChunkZ() {
        return chunkZ;
    }

    public UUID getOwner() {
        return owner;
    }

    public String getOwnerName() {
        return ownerName;
    }

    public void setOwnerName(String ownerName) {
        this.ownerName = ownerName;
    }

    public boolean isMember(UUID uuid) {
        return owner.equals(uuid) || trusted.contains(uuid);
    }

    public boolean isTrusted(UUID uuid) {
        return trusted.contains(uuid);
    }

    public void addTrusted(UUID uuid, String name) {
        trusted.add(uuid);
        trustedNames.put(uuid, name);
    }

    public void removeTrusted(UUID uuid) {
        trusted.remove(uuid);
        trustedNames.remove(uuid);
    }

    public Set<UUID> getTrusted() {
        return trusted;
    }

    public String getTrustedName(UUID uuid) {
        return trustedNames.getOrDefault(uuid, "Unknown");
    }

    public boolean isBuild() {
        return build;
    }

    public void setBuild(boolean build) {
        this.build = build;
    }

    public boolean isContainers() {
        return containers;
    }

    public void setContainers(boolean containers) {
        this.containers = containers;
    }

    public boolean isInteract() {
        return interact;
    }

    public void setInteract(boolean interact) {
        this.interact = interact;
    }

    public boolean isPvp() {
        return pvp;
    }

    public void setPvp(boolean pvp) {
        this.pvp = pvp;
    }

    public boolean isExplosions() {
        return explosions;
    }

    public void setExplosions(boolean explosions) {
        this.explosions = explosions;
    }

    public boolean isMobGriefing() {
        return mobGriefing;
    }

    public void setMobGriefing(boolean mobGriefing) {
        this.mobGriefing = mobGriefing;
    }
}
