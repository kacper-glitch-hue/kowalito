package pl.molw.kowal;

import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;

public final class KowalCommand implements CommandExecutor, TabCompleter {
    private static final List<String> SUB = List.of("naprawa", "kowadlo", "zamiana", "ksiega", "reload", "help");

    private final MolwKowal plugin;
    private final KowalGui gui;
    private final KowalActions actions;

    public KowalCommand(MolwKowal plugin, KowalGui gui, KowalActions actions) {
        this.plugin = plugin;
        this.gui = gui;
        this.actions = actions;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (args.length > 0 && args[0].equalsIgnoreCase("reload")) {
            if (!sender.hasPermission("kowal.reload")) {
                plugin.send(sender, "no-permission");
                return true;
            }
            plugin.reload();
            plugin.send(sender, "reloaded");
            return true;
        }

        if (!(sender instanceof Player p)) {
            plugin.send(sender, "only-player");
            return true;
        }
        if (!p.hasPermission("kowal.use")) {
            plugin.send(p, "no-permission");
            return true;
        }

        if (args.length == 0) {
            gui.open(p);
            return true;
        }

        switch (args[0].toLowerCase()) {
            case "naprawa", "repair" -> actions.repair(p);
            case "kowadlo", "anvil" -> actions.anvil(p);
            case "zamiana", "swap" -> actions.swap(p);
            case "ksiega", "book" -> actions.removeBook(p);
            default -> {
                for (String l : plugin.getConfig().getStringList("messages.help")) p.sendMessage(Text.color(l));
            }
        }
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command cmd, String alias, String[] args) {
        List<String> out = new ArrayList<>();
        if (args.length == 1) {
            for (String s : SUB) {
                if (s.equals("reload") && !sender.hasPermission("kowal.reload")) continue;
                if (s.startsWith(args[0].toLowerCase())) out.add(s);
            }
        }
        return out;
    }
}
