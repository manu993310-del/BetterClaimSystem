package com.better.claimsystem;

import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.OfflinePlayer;
import org.bukkit.Sound;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

public class ClaimCommand implements CommandExecutor, TabCompleter {

    private final BetterClaimSystem plugin;

    public ClaimCommand(BetterClaimSystem plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (label.equalsIgnoreCase("unclaim")) {
            if (!(sender instanceof Player player)) {
                sender.sendMessage(plugin.getMsg("only-players"));
                return true;
            }
            handleUnclaim(player);
            return true;
        }

        if (args.length > 0 && args[0].equalsIgnoreCase("reload")) {
            if (!sender.hasPermission("betterclaim.admin")) {
                sender.sendMessage(plugin.getMsg("no-permission"));
                return true;
            }
            plugin.reloadConfig();
            plugin.getClaimManager().loadClaims();
            sender.sendMessage(plugin.getMsg("config-reloaded"));
            return true;
        }

        if (!(sender instanceof Player player)) {
            sender.sendMessage(plugin.getMsg("only-players"));
            return true;
        }

        if (!player.hasPermission("betterclaim.use")) {
            player.sendMessage(plugin.getMsg("no-permission"));
            return true;
        }

        ClaimManager manager = plugin.getClaimManager();
        Chunk chunk = player.getLocation().getChunk();
        ClaimData existing = manager.getClaimAt(chunk);

        if (args.length == 0) {
            if (existing == null) {
                handleClaim(player, chunk);
            } else if (existing.getOwner().equals(player.getUniqueId()) || player.hasPermission("betterclaim.admin")) {
                plugin.getClaimGUI().openMainMenu(player, existing);
            } else {
                player.sendMessage(plugin.getMsg("already-claimed").replace("%owner%", existing.getOwnerName()));
            }
            return true;
        }

        String sub = args[0].toLowerCase();
        switch (sub) {
            case "help" -> sendHelp(player);
            case "menu", "gui", "settings" -> {
                if (existing == null) {
                    player.sendMessage(plugin.getMsg("not-claimed"));
                } else if (!existing.getOwner().equals(player.getUniqueId()) && !player.hasPermission("betterclaim.admin")) {
                    player.sendMessage(plugin.getMsg("not-owner").replace("%owner%", existing.getOwnerName()));
                } else {
                    plugin.getClaimGUI().openMainMenu(player, existing);
                }
            }
            case "unclaim" -> handleUnclaim(player);
            case "border" -> {
                manager.showChunkBorder(player, chunk);
                player.sendMessage(plugin.getMsg("border-shown"));
            }
            case "info" -> {
                if (existing == null) {
                    player.sendMessage(plugin.getMsg("not-claimed"));
                } else {
                    player.sendMessage(plugin.color("&8&m----------------------------------------"));
                    player.sendMessage(plugin.color("&a&lClaim Info &7(" + existing.getChunkX() + ", " + existing.getChunkZ() + ")"));
                    player.sendMessage(plugin.color("&7Owner: &f" + existing.getOwnerName()));
                    player.sendMessage(plugin.color("&7Trusted Members: &e" + existing.getTrusted().size()));
                    player.sendMessage(plugin.color("&7Flags: &fBuild=" + fmt(existing.isBuild())
                            + " &fContainers=" + fmt(existing.isContainers())
                            + " &fPvP=" + fmt(existing.isPvp())));
                    player.sendMessage(plugin.color("&8&m----------------------------------------"));
                }
            }
            case "list" -> {
                List<ClaimData> myClaims = manager.getPlayerClaims(player.getUniqueId());
                int max = plugin.getConfig().getInt("settings.max-claims-per-player", 10);
                player.sendMessage(plugin.color("&a&lYour Claims &7(" + myClaims.size() + "/" + max + "):"));
                if (myClaims.isEmpty()) {
                    player.sendMessage(plugin.color("&7You have not claimed any chunks yet."));
                } else {
                    for (ClaimData c : myClaims) {
                        player.sendMessage(plugin.color("&8- &fWorld: &e" + c.getWorldName()
                                + " &8| &fChunk: &a" + c.getChunkX() + ", " + c.getChunkZ()));
                    }
                }
            }
            case "trust" -> {
                if (args.length < 2) {
                    player.sendMessage(plugin.color("&cUsage: /claim trust <player>"));
                    return true;
                }
                if (existing == null) {
                    player.sendMessage(plugin.getMsg("not-claimed"));
                    return true;
                }
                if (!existing.getOwner().equals(player.getUniqueId()) && !player.hasPermission("betterclaim.admin")) {
                    player.sendMessage(plugin.getMsg("not-owner").replace("%owner%", existing.getOwnerName()));
                    return true;
                }
                Player target = Bukkit.getPlayerExact(args[1]);
                if (target == null) {
                    player.sendMessage(plugin.getMsg("player-not-found").replace("%player%", args[1]));
                    return true;
                }
                if (target.getUniqueId().equals(existing.getOwner())) {
                    player.sendMessage(plugin.getMsg("cannot-trust-self"));
                    return true;
                }
                if (existing.isTrusted(target.getUniqueId())) {
                    player.sendMessage(plugin.getMsg("already-trusted").replace("%player%", target.getName()));
                    return true;
                }
                existing.addTrusted(target.getUniqueId(), target.getName());
                manager.saveClaims();
                player.sendMessage(plugin.getMsg("trust-added").replace("%player%", target.getName()));
            }
            case "untrust" -> {
                if (args.length < 2) {
                    player.sendMessage(plugin.color("&cUsage: /claim untrust <player>"));
                    return true;
                }
                if (existing == null) {
                    player.sendMessage(plugin.getMsg("not-claimed"));
                    return true;
                }
                if (!existing.getOwner().equals(player.getUniqueId()) && !player.hasPermission("betterclaim.admin")) {
                    player.sendMessage(plugin.getMsg("not-owner").replace("%owner%", existing.getOwnerName()));
                    return true;
                }
                UUID targetId = null;
                String targetName = args[1];
                for (UUID uuid : existing.getTrusted()) {
                    if (existing.getTrustedName(uuid).equalsIgnoreCase(args[1])) {
                        targetId = uuid;
                        targetName = existing.getTrustedName(uuid);
                        break;
                    }
                }
                if (targetId == null) {
                    OfflinePlayer offline = Bukkit.getOfflinePlayerIfCached(args[1]);
                    if (offline != null && existing.isTrusted(offline.getUniqueId())) {
                        targetId = offline.getUniqueId();
                    }
                }
                if (targetId == null) {
                    player.sendMessage(plugin.getMsg("not-trusted").replace("%player%", args[1]));
                    return true;
                }
                existing.removeTrusted(targetId);
                manager.saveClaims();
                player.sendMessage(plugin.getMsg("trust-removed").replace("%player%", targetName));
            }
            default -> sendHelp(player);
        }
        return true;
    }

    private void handleClaim(Player player, Chunk chunk) {
        List<String> allowedWorlds = plugin.getConfig().getStringList("settings.allowed-worlds");
        if (!allowedWorlds.contains(chunk.getWorld().getName())) {
            player.sendMessage(plugin.getMsg("world-disabled"));
            return;
        }

        ClaimManager manager = plugin.getClaimManager();
        int maxClaims = plugin.getConfig().getInt("settings.max-claims-per-player", 10);
        if (!player.hasPermission("betterclaim.unlimited")
                && manager.getPlayerClaims(player.getUniqueId()).size() >= maxClaims) {
            player.sendMessage(plugin.getMsg("max-claims-reached").replace("%max%", String.valueOf(maxClaims)));
            return;
        }

        manager.createClaim(player, chunk);
        player.playSound(player.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 1f, 1.2f);
        player.sendMessage(plugin.getMsg("claim-success")
                .replace("%x%", String.valueOf(chunk.getX()))
                .replace("%z%", String.valueOf(chunk.getZ())));

        if (plugin.getConfig().getBoolean("settings.show-border-particles", true)) {
            manager.showChunkBorder(player, chunk);
        }
    }

    private void handleUnclaim(Player player) {
        Chunk chunk = player.getLocation().getChunk();
        ClaimManager manager = plugin.getClaimManager();
        ClaimData existing = manager.getClaimAt(chunk);

        if (existing == null) {
            player.sendMessage(plugin.getMsg("not-claimed"));
            return;
        }
        if (!existing.getOwner().equals(player.getUniqueId()) && !player.hasPermission("betterclaim.admin")) {
            player.sendMessage(plugin.getMsg("not-owner").replace("%owner%", existing.getOwnerName()));
            return;
        }

        manager.removeClaim(existing);
        player.playSound(player.getLocation(), Sound.ENTITY_ITEM_BREAK, 1f, 1f);
        player.sendMessage(plugin.getMsg("unclaim-success")
                .replace("%x%", String.valueOf(chunk.getX()))
                .replace("%z%", String.valueOf(chunk.getZ())));
    }

    private void sendHelp(Player player) {
        player.sendMessage(plugin.color("&8&m----------------------------------------"));
        player.sendMessage(plugin.color("&a&lBetterClaimSystem Commands:"));
        player.sendMessage(plugin.color("&e/claim &7- Claim current chunk or open settings GUI"));
        player.sendMessage(plugin.color("&e/claim menu &7- Open the claim settings GUI"));
        player.sendMessage(plugin.color("&e/claim trust <player> &7- Allow a friend in your claim"));
        player.sendMessage(plugin.color("&e/claim untrust <player> &7- Remove a friend from your claim"));
        player.sendMessage(plugin.color("&e/claim list &7- View all your claimed chunks"));
        player.sendMessage(plugin.color("&e/claim info &7- View details of the current chunk"));
        player.sendMessage(plugin.color("&e/claim border &7- Show chunk boundary particles"));
        player.sendMessage(plugin.color("&e/unclaim &7- Unclaim the current chunk"));
        player.sendMessage(plugin.color("&8&m----------------------------------------"));
    }

    private String fmt(boolean b) {
        return b ? "&aON" : "&cOFF";
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (alias.equalsIgnoreCase("unclaim")) return List.of();
        if (args.length == 1) {
            List<String> subs = new ArrayList<>(Arrays.asList(
                    "menu", "trust", "untrust", "list", "info", "border", "unclaim", "help"));
            if (sender.hasPermission("betterclaim.admin")) {
                subs.add("reload");
            }
            return subs.stream()
                    .filter(s -> s.startsWith(args[0].toLowerCase()))
                    .toList();
        }
        if (args.length == 2 && (args[0].equalsIgnoreCase("trust") || args[0].equalsIgnoreCase("untrust"))) {
            return Bukkit.getOnlinePlayers().stream()
                    .map(Player::getName)
                    .filter(name -> name.toLowerCase().startsWith(args[1].toLowerCase()))
                    .toList();
        }
        return List.of();
    }
}
