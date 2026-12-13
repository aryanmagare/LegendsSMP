package com.legendssmp.command;

import com.legendssmp.profile.PlayerProfile;
import com.legendssmp.profile.ProfileService;
import com.legendssmp.profile.Progression;
import java.util.List;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;

/** /legendssmp profile, give and reset. */
public final class AdminCommands {

    private AdminCommands() {
    }

    public static void register(CommandTree tree, ProfileService profiles, Progression progression,
            double maxEnergy) {
        tree.admin("profile", "<player>", (sender, args) -> {
            PlayerProfile profile = profile(profiles, CommandTree.onlinePlayer(args, 0));
            sender.sendMessage(Component.text(profile.name() + ": level " + profile.level() + ", XP " + profile.xp()
                    + ", energy " + (int) profile.energy() + ", coins " + profile.coins() + ", essence "
                    + profile.essence().map(e -> e.displayName()).orElse("None")));
        }, CommandTree::playerNames);

        tree.admin("give", "<xp|coins|energy> <player> <amount>", (sender, args) -> {
            String kind = CommandTree.arg(args, 0, "type");
            Player target = CommandTree.onlinePlayer(args, 1);
            long amount = CommandTree.amount(args, 2);
            PlayerProfile profile = profile(profiles, target);
            switch (kind) {
                case "xp" -> progression.reward(target, amount, 0);
                case "coins" -> progression.reward(target, 0, amount);
                case "energy" -> profile.restoreEnergy(amount, maxEnergy);
                default -> throw new CommandTree.Invalid("Type must be xp, coins or energy.");
            }
            sender.sendMessage(Component.text("Gave " + amount + " " + kind + " to " + target.getName() + "."));
        }, args -> args.length == 1 ? List.of("xp", "coins", "energy") : CommandTree.playerNames(args));

        tree.admin("reset", "<player>", (sender, args) -> {
            Player target = CommandTree.onlinePlayer(args, 0);
            PlayerProfile profile = profile(profiles, target);
            profile.resetProgress(maxEnergy);
            profiles.save(profile);
            sender.sendMessage(Component.text("Reset " + target.getName() + ". Coins were kept."));
        }, CommandTree::playerNames);
    }

    private static PlayerProfile profile(ProfileService profiles, Player player) {
        return profiles.get(player.getUniqueId())
                .orElseThrow(() -> new CommandTree.Invalid("That profile is still loading."));
    }
}
