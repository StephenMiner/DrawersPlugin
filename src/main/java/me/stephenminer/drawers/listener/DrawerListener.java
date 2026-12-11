package me.stephenminer.drawers.listener;

import jdk.internal.loader.Loader;
import me.stephenminer.drawers.Drawers;
import me.stephenminer.drawers.drawer.DrawerHandler;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Barrel;
import org.bukkit.block.Block;
import org.bukkit.block.BlockState;
import org.bukkit.block.Lidded;
import org.bukkit.block.data.Directional;
import org.bukkit.block.data.Rotatable;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockDropItemEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.util.BlockVector;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class DrawerListener implements Listener {
    private final Drawers plugin;
    private final DrawerHandler drawerHandler;
    private final Map<BlockVector, DrawerData> cachedPositions;

    public DrawerListener(){
        this.plugin = JavaPlugin.getPlugin(Drawers.class);
        this.drawerHandler = new DrawerHandler();
        cachedPositions = new HashMap<>();
    }


    @EventHandler
    public void placeDrawer(BlockPlaceEvent event){
        ItemStack item = event.getItemInHand();
        if (item.getType() != Material.BARREL) return;
        ItemMeta meta = item.getItemMeta();
        if (meta.getPersistentDataContainer().has(plugin.drawerId, PersistentDataType.STRING)){
            Block block = event.getBlockPlaced();
            BlockState state = block.getState();
            System.out.println(3333);
            if (state instanceof Barrel){
                Barrel barrel = (Barrel) state;
                PersistentDataContainer container = barrel.getPersistentDataContainer();
                container.set(plugin.drawerId, PersistentDataType.STRING, meta.getPersistentDataContainer().get(plugin.drawerId, PersistentDataType.STRING));
                event.getPlayer().sendMessage(ChatColor.GREEN + "Drawer Placed");
                state.update(true);
            }
        }
    }

    /*
    @EventHandler
    public void breakDrawer(BlockBreakEvent event){
        Block block = event.getBlock();
        BlockState state = block.getState();
        if (state instanceof Barrel){
            Barrel barrel = (Barrel) state;
            PersistentDataContainer container = barrel.getPersistentDataContainer();
            if (container.has(plugin.drawerId, PersistentDataType.STRING)){
                String id = container.get(plugin.drawerId, PersistentDataType.STRING);
                byte[] sample = container.getOrDefault(plugin.drawerKey, PersistentDataType.BYTE_ARRAY, null);
                int[] count = container.getOrDefault(plugin.drawerCount, PersistentDataType.INTEGER_ARRAY, null);
                DrawerData data = new DrawerData(id, sample, count);
                cachedPositions.put(new BlockVector(block.getX(), block.getY(), block.getZ()), data);
                container.remove(plugin.drawerId);
                container.remove(plugin.drawerKey);
                container.remove(plugin.drawerCount);
            }
        }
    }

     */

    @EventHandler
    public void dropDrawer(BlockDropItemEvent event){
        BlockState state = event.getBlockState();
        if (state instanceof Barrel){
            Barrel barrel = (Barrel) state;
            PersistentDataContainer container = barrel.getPersistentDataContainer();
            if (container.has(plugin.drawerId, PersistentDataType.STRING)){
                String id = container.get(plugin.drawerId, PersistentDataType.STRING);
                byte[] sample = container.getOrDefault(plugin.drawerKey, PersistentDataType.BYTE_ARRAY, null);
                int[] count = container.getOrDefault(plugin.drawerCount, PersistentDataType.INTEGER_ARRAY, null);
                container.remove(plugin.drawerId);
                container.remove(plugin.drawerKey);
                container.remove(plugin.drawerCount);
                List<Item> items = event.getItems();
                int dropNum = items.size();
                for (int i = 0; i < dropNum; i++){
                    Item item = items.get(i);
                    if (item.getItemStack().getType() == Material.BARREL){
                        ItemStack stack = plugin.drawerItem();
                        if (!stack.hasItemMeta()) continue;
                        ItemMeta meta = stack.getItemMeta();
                        addDrawerData(meta, id, sample, count);
                        stack.setItemMeta(meta);
                        item.setItemStack(stack);
                        return;
                    }
                }
                //state.update(true);
            }
        }

    }

    private void addDrawerData(ItemMeta meta, String id, byte[] sample, int[] count){
        PersistentDataContainer container = meta.getPersistentDataContainer();
        container.set(plugin.drawerId, PersistentDataType.STRING, id);
        if (sample != null)
            container.set(plugin.drawerKey, PersistentDataType.BYTE_ARRAY, sample);
        if (count != null)
            container.set(plugin.drawerKey, PersistentDataType.INTEGER_ARRAY, count);
    }


    @EventHandler
    public void onClick(PlayerInteractEvent event){
        Action action = event.getAction();
        if (!event.hasBlock() || action == Action.PHYSICAL) return;
        Block block = event.getClickedBlock();
        BlockState state = block.getState();
        if (!blockIsDrawer(state)) return;
        event.setCancelled(true);
        Barrel barrel = (Barrel) state;
        Directional rot = (Directional) barrel.getBlockData();
        if (event.getBlockFace() != rot.getFacing()){
            System.out.println("wrong rotation");
            return;
        }
        Player player = event.getPlayer();
        World world = player.getWorld();
        boolean modifyStack = player.isSneaking();
        if (action == Action.LEFT_CLICK_BLOCK){
            ItemStack extracted = drawerHandler.extractItemStack(barrel, modifyStack);
            if (extracted == null) return;
            world.dropItemNaturally(player.getLocation(), extracted);
        }else if (action == Action.RIGHT_CLICK_BLOCK){
            if (player.isSneaking()){
                player.sendMessage(ChatColor.YELLOW + "Drawer contains: " + drawerHandler.storageDisplay(state));
                return;
            }
            if (!event.hasItem()) {
                System.out.println(23232);
                return;
            }
            ItemStack item = event.getItem();
            boolean inserted = drawerHandler.insertItemStack(barrel, item);
            System.out.println(inserted);

        }
    }


    private boolean blockIsDrawer(BlockState block){
        if (!(block instanceof Barrel)) return false;
        Barrel barrel = (Barrel) block;
        PersistentDataContainer container = barrel.getPersistentDataContainer();
        return container.has(plugin.drawerId, PersistentDataType.STRING);
    }


    public class DrawerData{
        private final String id;
        private final byte[] sample;
        private final int[] count;

        public DrawerData(String id, byte[] sample, int[] count){
            this.id = id;
            this.sample = sample;
            this.count = count;
        }

        public String id(){ return id; }
        public byte[] sample(){ return sample;}
        public int[] count(){ return count; }
    }

}
