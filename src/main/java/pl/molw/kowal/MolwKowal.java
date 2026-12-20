package pl.molw.kowal;

import org.bukkit.command.CommandSender;
import org.bukkit.plugin.java.JavaPlugin;

public final class MolwKowal extends JavaPlugin {

    private KowalGui gui;
    private KowalActions actions;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        actions = new KowalActions(this);
        gui = new KowalGui(this, actions);
        getServer().getPluginManager().registerEvents(gui, this);

        KowalCommand cmd = new KowalCommand(this, gui, actions);
        getCommand("kowal").setExecutor(cmd);
        getCommand("kowal").setTabCompleter(cmd);
        getLogger().info("MolwKowal wlaczony.");
    }

    public void reload() {
        reloadConfig();
    }

    /** Wiadomosc z configu: msg("repaired") albo msg("not-enough-levels", "%levels%", "5"). */
    public String msg(String key, String... kv) {
        String s = getConfig().getString("messages." + key, "&c[brak: messages." + key + "]");
        for (int i = 0; i + 1 < kv.length; i += 2) s = s.replace(kv[i], kv[i + 1]);
        return Text.color(getConfig().getString("messages.prefix", "") + s);
    }

    public void send(CommandSender to, String key, String... kv) {
        to.sendMessage(msg(key, kv));
    }
}
