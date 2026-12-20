package pl.molw.kowal;

import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;

import java.util.HashMap;
import java.util.Map;

public final class KowalGui implements Listener {

    static final class Holder implements InventoryHolder {
        final Map<Integer, String> actions = new HashMap<>();
        Inventory inv;

        @Override
        public Inventory getInventory() {
            return inv;
        }
    }

    private final MolwKowal plugin;
    private final KowalActions actions;

    public KowalGui(MolwKowal plugin, KowalActions actions) {
        this.plugin = plugin;
        this.actions = actions;
    }

    public void open(Player p) {
        FileConfiguration c = plugin.getConfig();
        int rows = Math.max(1, Math.min(6, c.getInt("gui.rows", 5)));
        int size = rows * 9;

        Holder h = new Holder();
        String title = Text.color(Text.papi(p, c.getString("gui.title", "&8Kowal")));
        Inventory inv = Bukkit.createInventory(h, size, title);
        h.inv = inv;

        Map<String, String> ph = new HashMap<>();
        ph.put("%chance%", String.valueOf(c.getInt("swap.chance", 100)));
        ph.put("%repair_cost%", String.valueOf(c.getInt("repair.cost-levels", 0)));
        ph.put("%swap_cost_up%", String.valueOf(c.getInt("swap.cost-levels-up", 0)));
        ph.put("%swap_cost_down%", String.valueOf(c.getInt("swap.cost-levels-down", 0)));

        ConfigurationSection deco = c.getConfigurationSection("decorations");
        if (deco != null) {
            for (String key : deco.getKeys(false)) {
                ConfigurationSection s = deco.getConfigurationSection(key);
                if (s == null) continue;
                ItemStack it = ItemUtil.build(s, ph);
                for (int slot : s.getIntegerList("slots")) {
                    if (slot >= 0 && slot < size) inv.setItem(slot, it.clone());
                }
            }
        }

        ConfigurationSection btns = c.getConfigurationSection("buttons");
        if (btns != null) {
            for (String key : btns.getKeys(false)) {
                ConfigurationSection s = btns.getConfigurationSection(key);
                if (s == null || !s.getBoolean("enabled", true)) continue;
                int slot = s.getInt("slot", -1);
                if (slot < 0 || slot >= size) continue;
                inv.setItem(slot, ItemUtil.build(s, ph));
                h.actions.put(slot, key);
            }
        }

        p.openInventory(inv);
    }

    @EventHandler
    public void onClick(InventoryClickEvent e) {
        if (!(e.getView().getTopInventory().getHolder() instanceof Holder h)) return;
        e.setCancelled(true);
        if (e.getClickedInventory() == null || e.getClickedInventory() != e.getView().getTopInventory()) return;
        if (!(e.getWhoClicked() instanceof Player p)) return;

        String id = h.actions.get(e.getSlot());
        if (id == null) return;

        actions.sound(p, "click");
        switch (id) {
            case "repair" -> actions.repair(p);
            case "anvil" -> actions.anvil(p);
            case "swap" -> actions.swap(p);
            case "remove-book" -> actions.removeBook(p);
            default -> { }
        }
    }

    @EventHandler
    public void onDrag(InventoryDragEvent e) {
        if (e.getView().getTopInventory().getHolder() instanceof Holder) e.setCancelled(true);
    }
}
