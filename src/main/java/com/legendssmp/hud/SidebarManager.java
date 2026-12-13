package com.legendssmp.hud;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.scoreboard.Criteria;
import org.bukkit.scoreboard.DisplaySlot;
import org.bukkit.scoreboard.Objective;
import org.bukkit.scoreboard.Score;
import org.bukkit.scoreboard.Scoreboard;

/**
 * One scoreboard per online session. A board belongs to one Player object: a rejoin gets a new
 * object and therefore a new board, so a sidebar is never assumed to still be attached.
 */
public final class SidebarManager {

    private record Board(Player owner, Scoreboard scoreboard, Objective objective, List<Component> shown) {
    }

    private final Map<UUID, Board> boards = new HashMap<>();
    private SidebarStyle style = SidebarStyle.PAPER;

    public void style(SidebarStyle replacement) {
        style = replacement;
    }

    public void show(Player player, List<Component> lines) {
        Board board = boards.get(player.getUniqueId());
        if (board == null || board.owner() != player) {
            board = create(player);
            boards.put(player.getUniqueId(), board);
        }
        if (player.getScoreboard() != board.scoreboard()) {
            player.setScoreboard(board.scoreboard());
        }
        for (int i = 0; i < lines.size(); i++) {
            boolean isNew = i >= board.shown().size();
            if (isNew || !board.shown().get(i).equals(lines.get(i))) {
                Score score = board.objective().getScore("line" + i);
                score.setScore(lines.size() - i);
                style.text(score, lines.get(i));
                if (isNew) {
                    board.shown().add(lines.get(i));
                } else {
                    board.shown().set(i, lines.get(i));
                }
            }
        }
    }

    private Board create(Player player) {
        Scoreboard scoreboard = Bukkit.getScoreboardManager().getNewScoreboard();
        Objective objective = scoreboard.registerNewObjective("legends", Criteria.DUMMY, SidebarBuilder.TITLE);
        objective.setDisplaySlot(DisplaySlot.SIDEBAR);
        style.prepare(objective);
        return new Board(player, scoreboard, objective, new ArrayList<>());
    }

    public void remove(Player player) {
        Board board = boards.remove(player.getUniqueId());
        if (board != null && player.getScoreboard() == board.scoreboard()) {
            player.setScoreboard(Bukkit.getScoreboardManager().getMainScoreboard());
        }
    }

    public boolean has(UUID player) {
        return boards.containsKey(player);
    }
}
