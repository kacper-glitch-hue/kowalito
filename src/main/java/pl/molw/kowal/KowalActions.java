package pl.molw.kowal;

import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.Damageable;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

public final class KowalActions {

    private static final List<String> SUFFIXES = List.of(
            "SWORD", "PICKAXE", "AXE", "SHOVEL", "HOE", "HELMET", "CHESTPLATE", "LEGGINGS", "BOOTS");

    private final MolwKowal plugin;

    public KowalActions(MolwKowal plugin) {
        this.plugin = plugin;
    }

    private FileConfiguration cfg() {
        return plugin.getConfig();
    }

    public void sound(Player p, String key) {
        String s = cfg().getString("sounds." + key);
        if (s == null || s.isBlank()) return;
        try {
            p.playSound(p.getLocation(), s, 1f, 1f);
        } catch (Throwable ignored) {
        }
    }

    /** Pobiera levele (jesli trzeba). false = brak wystarczajacej ilosci. */
    private boolean charge(Player p, int levels) {
        if (levels <= 0 || p.getGameMode() == GameMode.CREATIVE) return true;
        if (p.getLevel() < levels) {
            plugin.send(p, "not-enough-levels", "%levels%", String.valueOf(levels));
            sound(p, "fail");
            return false;
        }
        p.setLevel(p.getLevel() - levels);
        return true;
    }

    // ---------------- NAPRAWA ----------------
    public void repair(Player p) {
        if (!p.hasPermission("kowal.repair")) {
            plugin.send(p, "no-permission");
            return;
        }
        ItemStack it = p.getInventory().getItemInMainHand();
        if (ItemUtil.isAir(it)) {
            plugin.send(p, "no-item");
            sound(p, "fail");
            return;
        }
        ItemMeta meta = it.getItemMeta();
        if (!(meta instanceof Damageable d) || it.getType().getMaxDurability() <= 0) {
            plugin.send(p, "not-repairable");
            sound(p, "fail");
            return;
        }
        if (d.getDamage() <= 0) {
            plugin.send(p, "not-damaged");
            sound(p, "fail");
            return;
        }
        if (!charge(p, cfg().getInt("repair.cost-levels", 0))) return;

        d.setDamage(0);
        it.setItemMeta(meta);
        p.getInventory().setItemInMainHand(it);
        plugin.send(p, "repaired");
        sound(p, "success");
    }

    // ---------------- KOWADLO ----------------
    public void anvil(Player p) {
        if (!p.hasPermission("kowal.anvil")) {
            plugin.send(p, "no-permission");
            return;
        }
        p.closeInventory();
        Bukkit.getScheduler().runTask(plugin, () -> {
            try {
                // Paper: pelnoprawne kowadlo bez bloku
                p.getClass().getMethod("openAnvil", Location.class, boolean.class).invoke(p, null, true);
            } catch (Throwable t) {
                p.openInventory(Bukkit.createInventory(p, InventoryType.ANVIL));
            }
        });
    }

    // ---------------- ZAMIANA DIAMENT <-> NETHERITE ----------------
    private Material target(Material m, boolean up, boolean down) {
        String n = m.name();
        String prefixFrom;
        String prefixTo;
        if (n.startsWith("DIAMOND_") && up) {
            prefixFrom = "DIAMOND_";
            prefixTo = "NETHERITE_";
        } else if (n.startsWith("NETHERITE_") && down) {
            prefixFrom = "NETHERITE_";
            prefixTo = "DIAMOND_";
        } else {
            return null;
        }
        String rest = n.substring(prefixFrom.length());
        if (!SUFFIXES.contains(rest)) return null;
        return Material.getMaterial(prefixTo + rest);
    }

    public void swap(Player p) {
        if (!p.hasPermission("kowal.swap")) {
            plugin.send(p, "no-permission");
            return;
        }
        ItemStack it = p.getInventory().getItemInMainHand();
        if (ItemUtil.isAir(it)) {
            plugin.send(p, "no-item");
            sound(p, "fail");
            return;
        }

        boolean upOn = cfg().getBoolean("swap.diamond-to-netherite", true);
        boolean downOn = cfg().getBoolean("swap.netherite-to-diamond", true);
        Material to = target(it.getType(), upOn, downOn);
        if (to == null) {
            boolean wouldBe = target(it.getType(), true, true) != null;
            plugin.send(p, wouldBe ? "swap-disabled" : "cant-swap");
            sound(p, "fail");
            return;
        }

        boolean goingUp = it.getType().name().startsWith("DIAMOND_");
        int cost = cfg().getInt(goingUp ? "swap.cost-levels-up" : "swap.cost-levels-down", 0);
        if (!charge(p, cost)) return;

        double chance = cfg().getDouble("swap.chance", 100);
        if (ThreadLocalRandom.current().nextDouble() * 100.0 >= chance) {
            if (cfg().getBoolean("swap.fail-destroys-item", false)) {
                p.getInventory().setItemInMainHand(null);
                plugin.send(p, "swap-failed-destroyed");
            } else {
                plugin.send(p, "swap-failed");
            }
            sound(p, "fail");
            return;
        }

        ItemMeta oldMeta = it.getItemMeta();
        int oldMax = it.getType().getMaxDurability();
        int oldDmg = (oldMeta instanceof Damageable od) ? od.getDamage() : 0;

        ItemStack neu = new ItemStack(to, it.getAmount());
        if (oldMeta != null) neu.setItemMeta(oldMeta);

        ItemMeta nm = neu.getItemMeta();
        if (nm instanceof Damageable nd) {
            int newMax = to.getMaxDurability();
            if (cfg().getBoolean("swap.keep-durability-percent", true) && oldMax > 0) {
                nd.setDamage((int) Math.round(((double) oldDmg / oldMax) * newMax));
            } else {
                nd.setDamage(0);
            }
            neu.setItemMeta(nm);
        }

        p.getInventory().setItemInMainHand(neu);
        String nice = to.name().toLowerCase().replace('_', ' ');
        plugin.send(p, "swapped", "%item%", nice);
        sound(p, "success");
    }

    // ---------------- ZDEJMIJ KSIEGE ----------------
    public void removeBook(Player p) {
        if (!p.hasPermission("kowal.book")) {
            plugin.send(p, "no-permission");
            return;
        }
        String cmd = cfg().getString("remove-book.command", "zdejmijksiege");
        if (cmd.startsWith("/")) cmd = cmd.substring(1);
        final String run = cmd.replace("%player%", p.getName());
        boolean console = "CONSOLE".equalsIgnoreCase(cfg().getString("remove-book.run-as", "PLAYER"));

        p.closeInventory();
        Bukkit.getScheduler().runTask(plugin, () -> {
            if (console) Bukkit.dispatchCommand(Bukkit.getConsoleSender(), run);
            else Bukkit.dispatchCommand(p, run);
        });
    }
}
