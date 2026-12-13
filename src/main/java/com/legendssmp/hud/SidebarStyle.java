package com.legendssmp.hud;

import io.papermc.paper.scoreboard.numbers.NumberFormat;
import net.kyori.adventure.text.Component;
import org.bukkit.scoreboard.Objective;
import org.bukkit.scoreboard.Score;

/** The Paper-only drawing calls. Separated because the test server does not implement them. */
public interface SidebarStyle {

    void prepare(Objective objective);

    void text(Score score, Component line);

    /** Hides the score numbers and shows each line as rich text. */
    SidebarStyle PAPER = new SidebarStyle() {
        @Override
        public void prepare(Objective objective) {
            objective.numberFormat(NumberFormat.blank());
        }

        @Override
        public void text(Score score, Component line) {
            score.customName(line);
        }
    };
}
