package com.legendssmp;

import com.legendssmp.command.AdminCommands;
import com.legendssmp.command.CommandTree;
import com.legendssmp.config.PluginConfig;
import com.legendssmp.config.SpecFile;
import com.legendssmp.gui.SkillMenuGUI;
import com.legendssmp.technique.AbilityListener;
import com.legendssmp.technique.Combat;
import com.legendssmp.technique.Cooldowns;
import com.legendssmp.technique.Effects;
import com.legendssmp.technique.Statuses;
import com.legendssmp.technique.TechniqueManager;
import com.legendssmp.technique.TechniqueRegistry;
import com.legendssmp.technique.TechniqueSpec;
import com.legendssmp.technique.Toolkit;
import com.legendssmp.technique.dragon.DragonKit;
import com.legendssmp.technique.storm.StormKit;
import com.legendssmp.technique.voidessence.VoidKit;
import com.legendssmp.gui.EssenceSelectionGui;
import com.legendssmp.gui.MainMenu;
import com.legendssmp.gui.MenuListener;
import com.legendssmp.hud.HudManager;
import com.legendssmp.persistence.Database;
import com.legendssmp.persistence.ProfileRepository;
import com.legendssmp.profile.KillRewardListener;
import com.legendssmp.profile.ProfileListener;
import com.legendssmp.profile.ProfileService;
import com.legendssmp.profile.Progression;
import com.legendssmp.task.EnergyRegenerationTask;
import java.io.IOException;
import java.sql.SQLException;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.concurrent.Executor;
import java.util.logging.Level;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;
import org.bukkit.event.Listener;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * Composition root. Services are built in dependency order, and each one that needs cleanup
 * registers a closer; closers run in reverse order on shutdown.
 */
public class LegendsSMP extends JavaPlugin {

    private final Deque<Runnable> closers = new ArrayDeque<>();
    private PluginConfig settings;
    private ProfileService profiles;
    private HudManager hud;
    private TechniqueManager techniques;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        loadSettings();
        Database database;
        try {
            database = Database.open(getDataFolder().toPath().resolve("legends.db"), getLogger());
        } catch (SQLException | IOException failed) {
            getLogger().log(Level.SEVERE, "Cannot open the database, so the plugin is stopping to protect data",
                    failed);
            getServer().getPluginManager().disablePlugin(this);
            return;
        }
        closers.push(database::close);

        Executor mainThread = task -> {
            if (isEnabled()) {
                getServer().getScheduler().runTask(this, task);
            }
        };
        profiles = new ProfileService(new ProfileRepository(database), mainThread);
        closers.push(profiles::saveAll);

        hud = new HudManager(profiles, this::settings);
        closers.push(hud::close);
        closers.push(MenuListener::closeAll);

        Toolkit kit = new Toolkit(new Combat(),
                new Effects(failed -> getLogger().log(Level.SEVERE, "An ability effect failed", failed)),
                new Statuses(System::currentTimeMillis));
        TechniqueRegistry registry = new TechniqueRegistry();
        StormKit.register(registry);
        new VoidKit().register(registry);
        DragonKit.register(registry);
        techniques = new TechniqueManager(registry, kit, new Cooldowns(System::currentTimeMillis), profiles,
                this::settings, getLogger());
        loadContent();
        closers.push(kit.effects()::cancelAll);
        hud.actionBarSource(techniques::status);

        Progression progression = new Progression(profiles, player -> {
            profiles.get(player.getUniqueId()).ifPresent(techniques::fillSlots);
            hud.refresh(player);
        });
        profiles.onReady(profile -> {
            Player player = getServer().getPlayer(profile.id());
            techniques.fillSlots(profile);
            if (player != null) {
                hud.refresh(player);
                if (profile.essence().isEmpty()) {
                    player.sendMessage(Component.text("Choose your essence with /essence."));
                }
            }
        });

        listen(new ProfileListener(profiles, getLogger()));
        listen(hud);
        listen(new MenuListener(task -> getServer().getScheduler().runTask(this, task)));
        listen(new KillRewardListener(progression, this::settings, entity -> false));

        listen(new AbilityListener(techniques, profiles, hud::refresh));

        repeat(kit.effects(), 1);
        repeat(kit.statuses()::prune, 200);
        repeat(new EnergyRegenerationTask(profiles, this::settings), 20);
        repeat(hud, 10);
        repeat(profiles::saveAll, settings.autosaveSeconds() * 20);

        List<MainMenu.Entry> menu = new ArrayList<>();
        menu.add(new MainMenu.Entry(Material.NETHER_STAR, "Essence", "View or choose your essence", this::openEssence));

        menu.add(new MainMenu.Entry(Material.BOOK, "Techniques", "Your techniques and slots", this::openSkills));

        CommandTree root = new CommandTree(sender -> onPlayer(sender, player ->
                new MainMenu(profiles, menu).open(player)));
        root.admin("reload", "", (sender, args) -> {
            reloadConfig();
            loadSettings();
            loadContent();
            sender.sendMessage(Component.text("LegendsSMP settings reloaded."));
        }, args -> List.of());
        root.admin("debug", "", (sender, args) -> sender.sendMessage(Component.text(
                "Version " + getPluginMeta().getVersion() + ", profiles loaded: " + profiles.online().size())),
                args -> List.of());
        AdminCommands.register(root, profiles, progression, settings.maxEnergy());
        command("legendssmp", root);
        command("essence", new CommandTree(sender -> onPlayer(sender, this::openEssence)));
        command("skills", new CommandTree(sender -> onPlayer(sender, this::openSkills)));

        // Players already online (after /reload) get profiles without a fresh login.
        getServer().getOnlinePlayers().forEach(player -> profiles.join(player.getUniqueId(), player.getName()));
        getLogger().info("Enabled" + (settings.debug() ? " (debug mode)" : ""));
    }

    @Override
    public void onDisable() {
        getServer().getScheduler().cancelTasks(this);
        while (!closers.isEmpty()) {
            try {
                closers.pop().run();
            } catch (RuntimeException failed) {
                getLogger().log(Level.SEVERE, "A shutdown step failed", failed);
            }
        }
        getLogger().info("Disabled");
    }

    private void loadSettings() {
        settings = PluginConfig.load(getConfig(), getLogger()::warning);
    }

    private void loadContent() {
        techniques.registry().specs(TechniqueSpec.load(
                SpecFile.load(this, "techniques.yml", getLogger()::warning), getLogger()::warning));
    }

    private void openEssence(Player player) {
        new EssenceSelectionGui(profiles, (chooser, essence) -> {
            profiles.get(chooser.getUniqueId()).ifPresent(profile -> {
                techniques.fillSlots(profile);
                profiles.save(profile);
            });
            hud.refresh(chooser);
        }).open(player);
    }

    private void openSkills(Player player) {
        if (profiles.get(player.getUniqueId()).map(profile -> profile.essence().isEmpty()).orElse(true)) {
            openEssence(player);
        } else {
            new SkillMenuGUI(profiles, techniques).open(player);
        }
    }

    public TechniqueManager techniques() {
        return techniques;
    }

    private void onPlayer(CommandSender sender, java.util.function.Consumer<Player> action) {
        if (sender instanceof Player player) {
            action.accept(player);
        } else {
            sender.sendMessage(Component.text("Only players can open menus."));
        }
    }

    private void listen(Listener listener) {
        getServer().getPluginManager().registerEvents(listener, this);
    }

    private void repeat(Runnable task, long ticks) {
        getServer().getScheduler().runTaskTimer(this, task, ticks, ticks);
    }

    private void command(String name, TabExecutor executor) {
        var command = getCommand(name);
        if (command == null) {
            throw new IllegalStateException("Command missing from plugin.yml: " + name);
        }
        command.setExecutor(executor);
        command.setTabCompleter(executor);
    }

    public PluginConfig settings() {
        return settings;
    }

    public ProfileService profiles() {
        return profiles;
    }

    public HudManager hud() {
        return hud;
    }
}
