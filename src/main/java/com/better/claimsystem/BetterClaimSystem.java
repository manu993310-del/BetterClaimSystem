package com.better.claimsystem;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;

public class BetterClaimSystem extends JavaPlugin {

    private ClaimManager claimManager;
    private ClaimGUI claimGUI;

    @Override
    public void onEnable() {
        saveDefaultConfig();

        this.claimManager = new ClaimManager(this);
        this.claimGUI = new ClaimGUI(this);

        ClaimCommand claimCommand = new ClaimCommand(this);
        PluginCommand claimCmd = getCommand("claim");
        if (claimCmd != null) {
            claimCmd.setExecutor(claimCommand);
            claimCmd.setTabCompleter(claimCommand);
        }

        PluginCommand unclaimCmd = getCommand("unclaim");
        if (unclaimCmd != null) {
            unclaimCmd.setExecutor(claimCommand);
            unclaimCmd.setTabCompleter(claimCommand);
        }

        getServer().getPluginManager().registerEvents(new ClaimListener(this), this);
        getServer().getPluginManager().registerEvents(claimGUI, this);

        getLogger().info("BetterClaimSystem has been enabled successfully!");
    }

    @Override
    public void onDisable() {
        if (claimManager != null) {
            claimManager.saveClaims();
        }
        getLogger().info("BetterClaimSystem disabled and all claims saved.");
    }

    public ClaimManager getClaimManager() {
        return claimManager;
    }

    public ClaimGUI getClaimGUI() {
        return claimGUI;
    }

    public Component color(String text) {
        return LegacyComponentSerializer.legacyAmpersand().deserialize(text);
    }

    public Component getMsg(String path, String... replacements) {
        String prefix = getConfig().getString("messages.prefix", "&8[&aBetterClaim&8] &r");
        String msg = getConfig().getString("messages." + path, "&cMissing message: " + path);
        for (int i = 0; i + 1 < replacements.length; i += 2) {
            msg = msg.replace(replacements[i], replacements[i + 1]);
        }
        return color(prefix + msg);
    }
}
