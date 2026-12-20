package pl.molw.kowal;

import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public final class ItemUtil {
    private ItemUtil() {}

    public static boolean isAir(ItemStack it) {
        return it == null || it.getType().isAir() || it.getAmount() <= 0;
    }

    /** Material zwykly albo "itemsadder:namespace:id". */
    public static ItemStack create(String mat) {
        if (mat == null) return new ItemStack(Material.STONE);
        if (mat.toLowerCase().startsWith("itemsadder:")) {
            String id = mat.substring("itemsadder:".length());
            try {
                Class<?> c = Class.forName("dev.lone.itemsadder.api.CustomStack");
                Object cs = c.getMethod("getInstance", String.class).invoke(null, id);
                if (cs != null) {
                    ItemStack st = (ItemStack) c.getMethod("getItemStack").invoke(cs);
                    if (st != null) return st.clone();
                }
            } catch (Throwable ignored) {
            }
            return new ItemStack(Material.BARRIER);
        }
        Material m = Material.matchMaterial(mat);
        return new ItemStack(m == null ? Material.STONE : m);
    }

    public static String rep(String s, Map<String, String> ph) {
        if (s == null) return "";
        for (Map.Entry<String, String> e : ph.entrySet()) {
            s = s.replace(e.getKey(), e.getValue());
        }
        return s;
    }

    public static ItemStack build(ConfigurationSection s, Map<String, String> ph) {
        ItemStack it = create(s.getString("material", "STONE"));
        if (it.getType().isAir()) return it;
        ItemMeta m = it.getItemMeta();
        if (m != null) {
            String name = s.getString("name");
            if (name != null) m.setDisplayName(Text.color(rep(name, ph)));
            List<String> lore = s.getStringList("lore");
            if (!lore.isEmpty()) {
                List<String> out = new ArrayList<>();
                for (String l : lore) out.add(Text.color(rep(l, ph)));
                m.setLore(out);
            }
            if (s.contains("model-data")) m.setCustomModelData(s.getInt("model-data"));
            m.addItemFlags(ItemFlag.values());
            it.setItemMeta(m);
        }
        return it;
    }
}
