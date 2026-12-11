package me.stephenminer.drawers;

import me.stephenminer.drawers.commands.GiveCmd;
import me.stephenminer.drawers.listener.DrawerListener;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.PluginManager;
import org.bukkit.plugin.java.JavaPlugin;

public final class Drawers extends JavaPlugin {
    public NamespacedKey drawerKey, drawerId, drawerCount, sampleLock;

    @Override
    public void onEnable() {
        this.drawerId = new NamespacedKey(this, "drawer-id");
        this.drawerKey = new NamespacedKey(this, "drawer-sample");
        this.drawerCount = new NamespacedKey(this, "drawer-count");
        this.sampleLock = new NamespacedKey( this, "sample-lock");
        // Plugin startup logic
        addCommands();
        registerEvents();
    }

    @Override
    public void onDisable() {
        // Plugin shutdown logic
    }

    private void addCommands(){
        GiveCmd giveCmd = new GiveCmd();
        getCommand("drawergive").setExecutor(giveCmd);
    }

    private void registerEvents(){
        PluginManager pm = this.getServer().getPluginManager();
        pm.registerEvents(new DrawerListener(), this);
    }


    public ItemStack drawerItem(){
        ItemStack item = new ItemStack(Material.BARREL);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(ChatColor.GREEN + "Drawer");
        PersistentDataContainer container = meta.getPersistentDataContainer();
        container.set(this.drawerId, PersistentDataType.STRING, "drawer");
        item.setItemMeta(meta);
        return item;
    }
}
