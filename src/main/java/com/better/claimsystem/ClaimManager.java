package com.better.claimsystem;

import org.bukkit.Chunk;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class ClaimManager {

    private final BetterClaimSystem plugin;
    private final Map<String, ClaimData> claims = new HashMap<>();
    private final File claimsFile;
    private FileConfiguration claimsConfig;

    public ClaimManager(BetterClaimSystem plugin) {
        this.plugin = plugin;
        this.claimsFile = new File(plugin.getDataFolder(), "claims.yml");
        loadClaims();
    }

    public void loadClaims() {
        claims.clear();
        if (!claimsFile.exists()) {
            try {
                plugin.getDataFolder().mkdirs();
                claimsFile.createNewFile();
            } catch (IOException e) {
                plugin.getLogger().severe("Could not create claims.yml!");
            }
        }
        claimsConfig = YamlConfiguration.loadConfiguration(claimsFile);
        ConfigurationSection section = claimsConfig.getConfigurationSection("claims");
        if (section == null) return;

        for (String key : section.getKeys(false)) {
            ConfigurationSection c = section.getConfigurationSection(key);
            if (c == null) continue;

            String worldName = c.getString("world");
            int x = c.getInt("x");
            int z = c.getInt("z");
            String ownerStr = c.getString("owner");
            String ownerName = c.getString("ownerName", "Unknown");
            if (worldName == null || ownerStr == null) continue;

            UUID owner = UUID.fromString(ownerStr);
            boolean build = c.getBoolean("flags.build", false);
            boolean containers = c.getBoolean("flags.containers", false);
            boolean interact = c.getBoolean("flags.interact", false);
            boolean pvp = c.getBoolean("flags.pvp", false);
            boolean explosions = c.getBoolean("flags.explosions", false);
            boolean mobGriefing = c.getBoolean("flags.mobGriefing", false);

            ClaimData data = new ClaimData(worldName, x, z, owner, ownerName,
                    build, containers, interact, pvp, explosions, mobGriefing);

            ConfigurationSection trustedSec = c.getConfigurationSection("trusted");
            if (trustedSec != null) {
                for (String uuidStr : trustedSec.getKeys(false)) {
                    data.addTrusted(UUID.fromString(uuidStr), trustedSec.getString(uuidStr, "Player"));
                }
            }

            claims.put(data.getKey(), data);
        }
    }

    public void saveClaims() {
        claimsConfig.set("claims", null);
        for (ClaimData data : claims.values()) {
            String base = "claims." + data.getKey().replace(":", "_");
            claimsConfig.set(base + ".world", data.getWorldName());
            claimsConfig.set(base + ".x", data.getChunkX());
            claimsConfig.set(base + ".z", data.getChunkZ());
            claimsConfig.set(base + ".owner", data.getOwner().toString());
            claimsConfig.set(base + ".ownerName", data.getOwnerName());

            claimsConfig.set(base + ".flags.build", data.isBuild());
            claimsConfig.set(base + ".flags.containers", data.isContainers());
            claimsConfig.set(base + ".flags.interact", data.isInteract());
            claimsConfig.set(base + ".flags.pvp", data.isPvp());
            claimsConfig.set(base + ".flags.explosions", data.isExplosions());
            claimsConfig.set(base + ".flags.mobGriefing", data.isMobGriefing());

            for (UUID trustedId : data.getTrusted()) {
                claimsConfig.set(base + ".trusted." + trustedId.toString(), data.getTrustedName(trustedId));
            }
        }
        try {
            claimsConfig.save(claimsFile);
        } catch (IOException e) {
            plugin.getLogger().severe("Could not save claims.yml!");
        }
    }

    public ClaimData getClaimAt(Chunk chunk) {
        String key = chunk.getWorld().getName() + ":" + chunk.getX() + ":" + chunk.getZ();
        return claims.get(key);
    }

    public ClaimData getClaimAt(Location location) {
        if (location == null || location.getWorld() == null) return null;
        return getClaimAt(location.getChunk());
    }

    public List<ClaimData> getPlayerClaims(UUID owner) {
        List<ClaimData> list = new ArrayList<>();
        for (ClaimData data : claims.values()) {
            if (data.getOwner().equals(owner)) {
                list.add(data);
            }
        }
        return list;
    }

    public ClaimData createClaim(Player player, Chunk chunk) {
        ClaimData data = new ClaimData(
                chunk.getWorld().getName(),
                chunk.getX(),
                chunk.getZ(),
                player.getUniqueId(),
                player.getName(),
                plugin.getConfig().getBoolean("default-flags.build", false),
                plugin.getConfig().getBoolean("default-flags.containers", false),
                plugin.getConfig().getBoolean("default-flags.interact", false),
                plugin.getConfig().getBoolean("default-flags.pvp", false),
                plugin.getConfig().getBoolean("default-flags.explosions", false),
                plugin.getConfig().getBoolean("default-flags.mob-griefing", false)
        );
        claims.put(data.getKey(), data);
        saveClaims();
        return data;
    }

    public void removeClaim(ClaimData data) {
        claims.remove(data.getKey());
        saveClaims();
    }

    public void showChunkBorder(Player player, Chunk chunk) {
        World world = chunk.getWorld();
        int minX = chunk.getX() << 4;
        int minZ = chunk.getZ() << 4;
        int maxX = minX + 16;
        int maxZ = minZ + 16;
        double y = player.getLocation().getY() + 1.0;

        for (int x = minX; x <= maxX; x++) {
            player.spawnParticle(Particle.HAPPY_VILLAGER, x, y, minZ, 1, 0, 0, 0, 0);
            player.spawnParticle(Particle.HAPPY_VILLAGER, x, y, maxZ, 1, 0, 0, 0, 0);
        }
        for (int z = minZ; z <= maxZ; z++) {
            player.spawnParticle(Particle.HAPPY_VILLAGER, minX, y, z, 1, 0, 0, 0, 0);
            player.spawnParticle(Particle.HAPPY_VILLAGER, maxX, y, z, 1, 0, 0, 0, 0);
        }
    }
}
