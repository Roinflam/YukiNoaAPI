package pers.tany.yukinoaapi.interfacepart.inventory;

import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.InventoryView;
import pers.tany.yukinoaapi.Main;
import pers.tany.yukinoaapi.interfacepart.scheduler.IScheduler;

import javax.annotation.Nonnull;

/**
 * 容器物品相关
 */
public interface IInventory {
    /**
     * 同步打开物品栏
     *
     * @param inventory 涉及物品栏
     * @param player    涉及玩家
     */
    static void openInventory(Inventory inventory, Player player) {
        IScheduler.runAtEntity(Main.plugin, player, () -> player.openInventory(inventory));
    }

    /**
     * 同步打开物品栏
     *
     * @param inventoryHolder 涉及物品栏
     * @param player          涉及玩家
     */
    static void openInventory(InventoryHolder inventoryHolder, Player player) {
        IScheduler.runAtEntity(Main.plugin, player, () -> player.openInventory(inventoryHolder.getInventory()));
    }

    /**
     * 同步打开物品栏
     *
     * @param inventoryView 涉及物品栏
     * @param player        涉及玩家
     */
    static void openInventory(InventoryView inventoryView, Player player) {
        IScheduler.runAtEntity(Main.plugin, player, () -> player.openInventory(inventoryView));
    }
}

