package me.stephenminer.drawers.drawer;

import me.stephenminer.drawers.Drawers;
import org.bukkit.block.Barrel;
import org.bukkit.block.BlockState;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.util.io.BukkitObjectInputStream;
import org.bukkit.util.io.BukkitObjectOutputStream;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;

public class DrawerHandler {
    private final Drawers plugin;

    public DrawerHandler(){
        this.plugin = JavaPlugin.getPlugin(Drawers.class);
    }



    public boolean insertItemStack(BlockState state, ItemStack item){

        ItemStack sample = sampleDrawer(state);
        if (sample != null && !item.isSimilar(sample)) {
            plugin.getLogger().warning("Items cannot stack"); // debug msg, to remove
            return false;
        }
        int[] storage = currentStorage(state);
        if (storage == null){
            plugin.getLogger().warning("Failed to read storage value, probably not a drawer!"); // debug msg
            return false;
        }
        int amount = item.getAmount();
        int max = item.getMaxStackSize();
        int stacks = amount / max;
        int leftover = amount % max;
        int leftoverSum = storage[1] + leftover;
        stacks += leftoverSum / max;
        leftover = leftoverSum % max;
        storage[0] += stacks;
        storage[1] = leftover;
        writeStorage(state, storage);
        writeSample(state, item);
       // state.update(true);
        item.setAmount(0);
        plugin.getLogger().info("Stacks: x" + storage[0] + " + " + storage[1]);
        return true;
    }

    public ItemStack extractItemStack(BlockState state, boolean removeStack){
        ItemStack sample = sampleDrawer(state);
        if (sample == null) return null; // nothing to extract
        int[] storage = currentStorage(state);
        if (storage == null){
            plugin.getLogger().warning("Failed to read storage value, probably not a drawer!");
            return null;
        }
        int stacks = storage[0];
        int max = sample.getMaxStackSize();

        int singular = storage[1];
        if (stacks == 0 && singular == 0) return null; // empty drawer
        ItemStack copy = new ItemStack(sample);
        if (removeStack){
            if (stacks > 0){
                copy.setAmount(max);
                stacks--;
                storage[0] = stacks;
            }else{
                copy.setAmount(singular);
                singular = 0;
                storage[1] = singular;
            }
        }else{
            if (singular > 0){
                copy.setAmount(1);
                singular--;
                storage[1] = singular;
            }else{
                copy.setAmount(1);
                stacks--;
                singular += (max - 1);
                storage[0] = stacks;
                storage[1] = singular;
            }
        }
        if (storage[0] == 0 && storage[1] == 0)
            writeSample(state, null);
        writeStorage(state, storage);
        storage = currentStorage(state);
        System.out.println(storage[0] + "," + storage[1]);
        return copy;
    }

    /**
     * Returns a sample of what kind of item is stored / should be stored
     * in this drawer block.
     * If we return null, then any item may be placed in the drawer provided it is a drawer block
     * @param state The instance of a Block that is a Drawer Block (has the Persistent Data)
     * @return The ItemStack that this drawer can store.
     */
    private ItemStack sampleDrawer(BlockState state){
        if (state instanceof Barrel){
            Barrel barrel = (Barrel) state;
            PersistentDataContainer container = barrel.getPersistentDataContainer();
            if (!container.has(plugin.drawerKey, PersistentDataType.BYTE_ARRAY)) return null;
            byte[] rawItem = container.get(plugin.drawerKey, PersistentDataType.BYTE_ARRAY);
            return itemFromBytes(rawItem);
        }
        return null;
    }


    private byte[] itemToBytes(ItemStack item){
        ByteArrayOutputStream outStream = new ByteArrayOutputStream();
        try {
            BukkitObjectOutputStream bukkitStream = new BukkitObjectOutputStream(outStream);
            bukkitStream.writeObject(item);
            byte[] itemBytes = outStream.toByteArray();
            bukkitStream.close();
            outStream.close();
            return itemBytes;
        }catch (IOException ex){
            plugin.getLogger().severe("Encountered error attempting to convert an item to bytes!");
            ex.printStackTrace();
        }
        return null;
    }

    private ItemStack itemFromBytes(byte[] itemBytes){
        if (itemBytes == null) return null;
        ByteArrayInputStream inStream = new ByteArrayInputStream(itemBytes);
        try {
            BukkitObjectInputStream bukkitStream = new BukkitObjectInputStream(inStream);
            ItemStack item = (ItemStack) bukkitStream.readObject();
            bukkitStream.close();
            inStream.close();
            return item;
        }catch (IOException ex){
            plugin.getLogger().severe("Encountered error attempting to convert bytes to an item!");
            ex.printStackTrace();
        } catch (ClassNotFoundException classEx){
            plugin.getLogger().severe("Failed to convert read object into a valid class!");
            classEx.printStackTrace();
        }
        return null;
    }

    public void writeStorage(BlockState state, int[] data){
        if (state instanceof Barrel){
            Barrel barrel = (Barrel) state;
            PersistentDataContainer container = barrel.getPersistentDataContainer();
            container.set(plugin.drawerCount, PersistentDataType.INTEGER_ARRAY, data);
            barrel.update();
        }
        // else not a drawer
    }

    public void writeSample(BlockState state, ItemStack item){
        if (state instanceof Barrel){
            Barrel barrel = (Barrel) state;

            PersistentDataContainer container = barrel.getPersistentDataContainer();
            if (item == null){
                container.remove(plugin.drawerKey);
                barrel.update(true);
                return;
            }
            ItemStack copy = new ItemStack(item);
            copy.setAmount(1);
            byte[] itemBytes = itemToBytes(copy);
            container.set(plugin.drawerKey, PersistentDataType.BYTE_ARRAY, itemBytes);
            barrel.update(true);
        }
    }


    public void lockDrawer(BlockState state, boolean lock){
         if (state instanceof Barrel){
             Barrel barrel = (Barrel) state;
             PersistentDataContainer container = barrel.getPersistentDataContainer();
             if (lock)
                 container.set(plugin.sampleLock, PersistentDataType.BYTE, (byte) 0);
             else container.remove(plugin.sampleLock);
             barrel.update(true);
         }
    }


    public boolean drawerLocked(BlockState state){
        if (state instanceof Barrel){
            Barrel barrel = (Barrel) state;
            PersistentDataContainer container = barrel.getPersistentDataContainer();
            return container.has(plugin.sampleLock, PersistentDataType.BYTE);
        }
        return false;
    }
    private int[] currentStorage(BlockState state){
        if (state instanceof Barrel){
            Barrel barrel = (Barrel) state;
            PersistentDataContainer container = barrel.getPersistentDataContainer();
            if (!container.has(plugin.drawerCount, PersistentDataType.INTEGER_ARRAY)) return new int[]{0, 0}; // empty drawer
            return container.get(plugin.drawerCount, PersistentDataType.INTEGER_ARRAY);
        }
        return null; // not a drawer
    }

    public String storageDisplay(BlockState state){
        int[] storage = currentStorage(state);
        ItemStack sample = sampleDrawer(state);
        if (sample == null) return "empty";
        return  storage[0] != 0 ? storage[0] + "x" + sample.getMaxStackSize() + " +" + storage[1] + " " + sample.getType().name() : storage[1] + " " + sample.getType().name();
    }

}
