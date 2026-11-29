package com.better.claimsystem;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.OfflinePlayer;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class ClaimGUI implements Listener {

    private final BetterClaimSystem plugin;

    public enum MenuType {
        MAIN,
        MEMBERS
    }

    public static class ClaimMenuHolder implements InventoryHolder {
        private final ClaimData claim;
        private final MenuType type;

        public ClaimMenuHolder(ClaimData claim, MenuType type) {
            this.claim = claim;
            this.type = type;
        }

        public ClaimData getClaim() {
            return claim;
        }

        public MenuType getType() {
            return type;
        }

        @Override
        public Inventory getInventory() {
            return null;
        }
    }

    public ClaimGUI(BetterClaimSystem plugin) {
        this.plugin = plugin;
    }

    public void openMainMenu(Player player, ClaimData claim) {
        ClaimMenuHolder holder = new ClaimMenuHolder(claim, MenuType.MAIN);
        Inventory inv = Bukkit.createInventory(holder, 27,
                plugin.color("&8Claim Settings &7(" + claim.getChunkX() + ", " + claim.getChunkZ() + ")"));

        ItemStack filler = createItem(Material.GRAY_STAINED_GLASS_PANE, "&7", List.of());
        for (int i = 0; i < 27; i++) {
            inv.setItem(i, filler);
        }

        // Info Item (Slot 4)
        inv.setItem(4, createItem(Material.GRASS_BLOCK, "&a&lClaim Information", List.of(
                "&7Owner: &f" + claim.getOwnerName(),
                "&7World: &f" + claim.getWorldName(),
                "&7Chunk: &f" + claim.getChunkX() + ", " + claim.getChunkZ(),
                "&7Trusted Members: &e" + claim.getTrusted().size()
        )));

        // Flag Toggles (Slots 10-16)
        inv.setItem(10, createFlagItem(Material.IRON_PICKAXE, "Build & Break", claim.isBuild(),
                "Allow outsiders to place and break blocks."));
        inv.setItem(11, createFlagItem(Material.CHEST, "Container Access", claim.isContainers(),
                "Allow outsiders to open chests, barrels, and furnaces."));
        inv.setItem(12, createFlagItem(Material.OAK_DOOR, "Doors & Switches", claim.isInteract(),
                "Allow outsiders to use doors, buttons, and levers."));
        inv.setItem(14, createFlagItem(Material.DIAMOND_SWORD, "PvP Combat", claim.isPvp(),
                "Allow players to fight inside this claim."));
        inv.setItem(15, createFlagItem(Material.TNT, "Explosions", claim.isExplosions(),
                "Allow TNT and Creeper explosions to damage blocks."));
        inv.setItem(16, createFlagItem(Material.CREEPER_HEAD, "Mob Griefing", claim.isMobGriefing(),
                "Allow Endermen and monsters to modify blocks."));

        // Bottom Controls
        inv.setItem(21, createItem(Material.PLAYER_HEAD, "&b&lTrusted Members", List.of(
                "&7Click to view and manage trusted players.",
                "&7Current members: &e" + claim.getTrusted().size()
        )));

        inv.setItem(23, createItem(Material.ENDER_EYE, "&a&lShow Claim Border", List.of(
                "&7Click to highlight the edges of this",
                "&7claimed chunk with particles."
        )));

        inv.setItem(26, createItem(Material.BARRIER, "&c&lUnclaim Chunk", List.of(
                "&7Click to remove your claim from this chunk.",
                "&cWarning: Anyone will be able to build here!"
        )));

        player.openInventory(inv);
    }

    public void openMembersMenu(Player player, ClaimData claim) {
        ClaimMenuHolder holder = new ClaimMenuHolder(claim, MenuType.MEMBERS);
        Inventory inv = Bukkit.createInventory(holder, 27, plugin.color("&8Trusted Members"));

        ItemStack filler = createItem(Material.GRAY_STAINED_GLASS_PANE, "&7", List.of());
        for (int i = 18; i < 27; i++) {
            inv.setItem(i, filler);
        }

        int slot = 0;
        for (UUID uuid : claim.getTrusted()) {
            if (slot >= 18) break;
            String name = claim.getTrustedName(uuid);
            ItemStack head = new ItemStack(Material.PLAYER_HEAD);
            SkullMeta meta = (SkullMeta) head.getItemMeta();
            if (meta != null) {
                OfflinePlayer offline = Bukkit.getOfflinePlayer(uuid);
                meta.setOwningPlayer(offline);
                meta.displayName(plugin.color("&e" + name));
                List<net.kyori.adventure.text.Component> lore = new ArrayList<>();
                lore.add(plugin.color("&7Status: &aTrusted"));
                lore.add(plugin.color("&cClick to untrust this player."));
                meta.lore(lore);
                head.setItemMeta(meta);
            }
            inv.setItem(slot++, head);
        }

        inv.setItem(22, createItem(Material.BOOK, "&e&lHow to Add Members", List.of(
                "&7Use the command in chat:",
                "&f/claim trust <player>",
                "&7to add a friend to this claim."
        )));

        inv.setItem(26, createItem(Material.ARROW, "&c&lBack to Settings", List.of(
                "&7Return to the main claim menu."
        )));

        player.openInventory(inv);
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getInventory().getHolder() instanceof ClaimMenuHolder holder)) return;
        event.setCancelled(true);

        if (!(event.getWhoClicked() instanceof Player player)) return;
        if (event.getCurrentItem() == null || event.getCurrentItem().getType() == Material.AIR) return;

        ClaimData claim = holder.getClaim();
        if (!claim.getOwner().equals(player.getUniqueId()) && !player.hasPermission("betterclaim.admin")) {
            player.closeInventory();
            player.sendMessage(plugin.getMsg("not-owner").replace("%owner%", claim.getOwnerName()));
            return;
        }

        int slot = event.getRawSlot();
        if (slot < 0 || slot >= 27) return;

        if (holder.getType() == MenuType.MAIN) {
            switch (slot) {
                case 10 -> {
                    claim.setBuild(!claim.isBuild());
                    saveAndRefresh(player, claim);
                }
                case 11 -> {
                    claim.setContainers(!claim.isContainers());
                    saveAndRefresh(player, claim);
                }
                case 12 -> {
                    claim.setInteract(!claim.isInteract());
                    saveAndRefresh(player, claim);
                }
                case 14 -> {
                    claim.setPvp(!claim.isPvp());
                    saveAndRefresh(player, claim);
                }
                case 15 -> {
                    claim.setExplosions(!claim.isExplosions());
                    saveAndRefresh(player, claim);
                }
                case 16 -> {
                    claim.setMobGriefing(!claim.isMobGriefing());
                    saveAndRefresh(player, claim);
                }
                case 21 -> {
                    player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 1f, 1f);
                    openMembersMenu(player, claim);
                }
                case 23 -> {
                    player.closeInventory();
                    player.playSound(player.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 1f, 1.2f);
                    plugin.getClaimManager().showChunkBorder(player,
                            player.getWorld().getChunkAt(claim.getChunkX(), claim.getChunkZ()));
                    player.sendMessage(plugin.getMsg("border-shown"));
                }
                case 26 -> {
                    player.closeInventory();
                    plugin.getClaimManager().removeClaim(claim);
                    player.playSound(player.getLocation(), Sound.ENTITY_ITEM_BREAK, 1f, 1f);
                    player.sendMessage(plugin.getMsg("unclaim-success")
                            .replace("%x%", String.valueOf(claim.getChunkX()))
                            .replace("%z%", String.valueOf(claim.getChunkZ())));
                }
            }
        } else if (holder.getType() == MenuType.MEMBERS) {
            if (slot == 26) {
                player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 1f, 1f);
                openMainMenu(player, claim);
                return;
            }
            if (slot < 18 && event.getCurrentItem().getType() == Material.PLAYER_HEAD) {
                ItemMeta meta = event.getCurrentItem().getItemMeta();
                if (meta instanceof SkullMeta skull && skull.getOwningPlayer() != null) {
                    UUID targetId = skull.getOwningPlayer().getUniqueId();
                    String targetName = claim.getTrustedName(targetId);
                    claim.removeTrusted(targetId);
                    plugin.getClaimManager().saveClaims();
                    player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 1f, 0.8f);
                    player.sendMessage(plugin.getMsg("trust-removed").replace("%player%", targetName));
                    openMembersMenu(player, claim);
                }
            }
        }
    }

    private void saveAndRefresh(Player player, ClaimData claim) {
        plugin.getClaimManager().saveClaims();
        player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 1f, 1.2f);
        openMainMenu(player, claim);
    }

    private ItemStack createFlagItem(Material material, String name, boolean enabled, String desc) {
        String status = enabled ? "&a&lENABLED (Allowed)" : "&c&lDISABLED (Protected)";
        return createItem(material, "&e&l" + name, List.of(
                "&7" + desc,
                "",
                "&7Status: " + status,
                "&8Click to toggle"
        ));
    }

    private ItemStack createItem(Material material, String name, List<String> loreLines) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.displayName(plugin.color(name));
            List<net.kyori.adventure.text.Component> lore = new ArrayList<>();
            for (String line : loreLines) {
                lore.add(plugin.color(line));
            }
            meta.lore(lore);
            item.setItemMeta(meta);
        }
        return item;
    }
}
