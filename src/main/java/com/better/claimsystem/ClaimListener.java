package com.better.claimsystem;

import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.Container;
import org.bukkit.block.data.Openable;
import org.bukkit.block.data.type.Switch;
import org.bukkit.entity.Monster;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockExplodeEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityChangeBlockEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.player.PlayerInteractEvent;

public class ClaimListener implements Listener {

    private final BetterClaimSystem plugin;

    public ClaimListener(BetterClaimSystem plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBlockBreak(BlockBreakEvent event) {
        Player player = event.getPlayer();
        if (player.hasPermission("betterclaim.admin")) return;

        ClaimData claim = plugin.getClaimManager().getClaimAt(event.getBlock().getLocation());
        if (claim == null) return;

        if (!claim.isMember(player.getUniqueId()) && !claim.isBuild()) {
            event.setCancelled(true);
            player.sendMessage(plugin.getMsg("action-denied").replace("%owner%", claim.getOwnerName()));
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBlockPlace(BlockPlaceEvent event) {
        Player player = event.getPlayer();
        if (player.hasPermission("betterclaim.admin")) return;

        ClaimData claim = plugin.getClaimManager().getClaimAt(event.getBlock().getLocation());
        if (claim == null) return;

        if (!claim.isMember(player.getUniqueId()) && !claim.isBuild()) {
            event.setCancelled(true);
            player.sendMessage(plugin.getMsg("action-denied").replace("%owner%", claim.getOwnerName()));
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onInteract(PlayerInteractEvent event) {
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK && event.getAction() != Action.PHYSICAL) return;
        Block block = event.getClickedBlock();
        if (block == null) return;

        Player player = event.getPlayer();
        if (player.hasPermission("betterclaim.admin")) return;

        ClaimData claim = plugin.getClaimManager().getClaimAt(block.getLocation());
        if (claim == null || claim.isMember(player.getUniqueId())) return;

        if (block.getState() instanceof Container || block.getType() == Material.ENDER_CHEST) {
            if (!claim.isContainers()) {
                event.setCancelled(true);
                player.sendMessage(plugin.getMsg("action-denied").replace("%owner%", claim.getOwnerName()));
            }
            return;
        }

        if (block.getBlockData() instanceof Openable
                || block.getBlockData() instanceof Switch
                || block.getType().name().contains("PRESSURE_PLATE")) {
            if (!claim.isInteract()) {
                event.setCancelled(true);
                if (event.getAction() == Action.RIGHT_CLICK_BLOCK) {
                    player.sendMessage(plugin.getMsg("action-denied").replace("%owner%", claim.getOwnerName()));
                }
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onPvP(EntityDamageByEntityEvent event) {
        if (!(event.getEntity() instanceof Player victim)) return;

        Player attacker = null;
        if (event.getDamager() instanceof Player p) {
            attacker = p;
        } else if (event.getDamager() instanceof Projectile proj && proj.getShooter() instanceof Player p) {
            attacker = p;
        }

        if (attacker == null || attacker.equals(victim)) return;
        if (attacker.hasPermission("betterclaim.admin")) return;

        ClaimData victimClaim = plugin.getClaimManager().getClaimAt(victim.getLocation());
        ClaimData attackerClaim = plugin.getClaimManager().getClaimAt(attacker.getLocation());

        if ((victimClaim != null && !victimClaim.isPvp()) || (attackerClaim != null && !attackerClaim.isPvp())) {
            event.setCancelled(true);
            attacker.sendMessage(plugin.color("&cPvP is disabled in this claimed area."));
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onEntityExplode(EntityExplodeEvent event) {
        event.blockList().removeIf(block -> {
            ClaimData claim = plugin.getClaimManager().getClaimAt(block.getLocation());
            return claim != null && !claim.isExplosions();
        });
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBlockExplode(BlockExplodeEvent event) {
        event.blockList().removeIf(block -> {
            ClaimData claim = plugin.getClaimManager().getClaimAt(block.getLocation());
            return claim != null && !claim.isExplosions();
        });
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onMobGrief(EntityChangeBlockEvent event) {
        if (!(event.getEntity() instanceof Monster)) return;
        ClaimData claim = plugin.getClaimManager().getClaimAt(event.getBlock().getLocation());
        if (claim != null && !claim.isMobGriefing()) {
            event.setCancelled(true);
        }
    }
}
