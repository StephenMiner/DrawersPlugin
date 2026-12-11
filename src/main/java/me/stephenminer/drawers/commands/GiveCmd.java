package me.stephenminer.drawers.commands;

import me.stephenminer.drawers.Drawers;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

public class GiveCmd implements CommandExecutor {
    private final Drawers plugin;

    public GiveCmd(){
        this.plugin = JavaPlugin.getPlugin(Drawers.class);
    }


    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args){
        if (!sender.hasPermission("drawers.commands.give")){
            sender.sendMessage(ChatColor.RED + "You do not have permission to use this command!");
            return false;
        }
        if (args.length < 3){
            sender.sendMessage(ChatColor.RED + "Not enough arguments!");
            sender.sendMessage(ChatColor.YELLOW + "Proper usage: /drawergive <drawer> <player> <amount>");
            return false;
        }
        String drawerId = args[0];
        Player player = Bukkit.getPlayerExact(args[1]);
        if (player == null){
            sender.sendMessage(ChatColor.RED + "Could not find Player with the name," + args[1]);
            return false;
        }

        player.getInventory().addItem(plugin.drawerItem());
        player.sendMessage(ChatColor.GREEN + "You've recieved an item!");
        return true;
    }
}
