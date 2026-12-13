package com.legendssmp.command;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Function;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;

/** A command with subcommands: permission checks, player-only checks, usage and tab completion. */
public final class CommandTree implements TabExecutor {

    /** Thrown by a handler to show the sender what was wrong with their input. */
    public static final class Invalid extends RuntimeException {
        public Invalid(String message) {
            super(message);
        }
    }

    private record Sub(String name, String permission, boolean playerOnly, String usage,
            BiConsumer<CommandSender, String[]> run, Function<String[], List<String>> complete) {
    }

    private final Map<String, Sub> subs = new LinkedHashMap<>();
    private final Consumer<CommandSender> root;

    public CommandTree(Consumer<CommandSender> root) {
        this.root = root;
    }

    /** A subcommand only players can use. */
    public CommandTree player(String name, String usage, BiConsumer<Player, String[]> run,
            Function<String[], List<String>> complete) {
        subs.put(name, new Sub(name, "legendssmp.use", true, usage,
                (sender, args) -> run.accept((Player) sender, args), complete));
        return this;
    }

    /** An operator subcommand, usable from the console. */
    public CommandTree admin(String name, String usage, BiConsumer<CommandSender, String[]> run,
            Function<String[], List<String>> complete) {
        subs.put(name, new Sub(name, "legendssmp.admin", false, usage, run, complete));
        return this;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        try {
            if (args.length == 0) {
                root.accept(sender);
                return true;
            }
            Sub sub = subs.get(args[0].toLowerCase(Locale.ROOT));
            if (sub == null) {
                usage(sender, label);
            } else if (!sender.hasPermission(sub.permission())) {
                throw new Invalid("You do not have permission to do that.");
            } else if (sub.playerOnly() && !(sender instanceof Player)) {
                throw new Invalid("Only players can use that.");
            } else {
                sub.run().accept(sender, Arrays.copyOfRange(args, 1, args.length));
            }
        } catch (Invalid invalid) {
            sender.sendMessage(Component.text(invalid.getMessage(), NamedTextColor.RED));
        }
        return true;
    }

    private void usage(CommandSender sender, String label) {
        subs.values().stream().filter(sub -> sender.hasPermission(sub.permission())).forEach(sub ->
                sender.sendMessage(Component.text("/" + label + " " + sub.name() + " " + sub.usage(),
                        NamedTextColor.GRAY)));
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String label, String[] args) {
        List<String> options = new ArrayList<>();
        if (args.length == 1) {
            subs.values().stream().filter(sub -> sender.hasPermission(sub.permission()))
                    .forEach(sub -> options.add(sub.name()));
        } else {
            Sub sub = subs.get(args[0].toLowerCase(Locale.ROOT));
            if (sub != null && sender.hasPermission(sub.permission())) {
                options.addAll(sub.complete().apply(Arrays.copyOfRange(args, 1, args.length)));
            }
        }
        String typed = args[args.length - 1].toLowerCase(Locale.ROOT);
        return options.stream().filter(option -> option.toLowerCase(Locale.ROOT).startsWith(typed)).toList();
    }

    public static String arg(String[] args, int index, String name) {
        if (index >= args.length) {
            throw new Invalid("Missing " + name + ".");
        }
        return args[index];
    }

    public static Player onlinePlayer(String[] args, int index) {
        Player player = Bukkit.getPlayerExact(arg(args, index, "player"));
        if (player == null) {
            throw new Invalid("That player is not online.");
        }
        return player;
    }

    public static long amount(String[] args, int index) {
        try {
            long value = Long.parseLong(arg(args, index, "amount"));
            if (value > 0 && value <= 1_000_000_000L) {
                return value;
            }
        } catch (NumberFormatException ignored) {
            // Reported below with the same message as an out-of-range number.
        }
        throw new Invalid("The amount must be a whole number from 1 to 1000000000.");
    }

    public static List<String> playerNames(String[] args) {
        return Bukkit.getOnlinePlayers().stream().map(Player::getName).toList();
    }
}
