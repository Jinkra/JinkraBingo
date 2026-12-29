package io.github.steaf23.bingoreloaded.data;

import io.github.steaf23.bingoreloaded.BingoReloaded;
import io.github.steaf23.bingoreloaded.cards.CardSize;
import io.github.steaf23.bingoreloaded.cards.TaskCard;
import io.github.steaf23.bingoreloaded.data.core.DataAccessor;
import io.github.steaf23.bingoreloaded.gameloop.phase.BingoGame;
import io.github.steaf23.bingoreloaded.player.team.BingoTeam;
import io.github.steaf23.bingoreloaded.player.team.TeamManager;
import io.github.steaf23.bingoreloaded.settings.BingoGamemode;

@Deprecated
public class RecoveryCardData {
    private final DataAccessor data = BingoReloaded.getDataAccessor("data/recovered");

    public boolean loadCards(BingoGame game) {
        boolean success = false;
        if (this.data.getBoolean("ended")) {
            return false;
        } else {
            BingoGamemode mode = BingoGamemode.fromDataString(this.data.getString("gamemode", ""));
            CardSize size = CardSize.fromWidth(this.data.getInt("size", 5));
            return game.getTeamManager().getActiveTeams().teamCount() == 0 ? false : success;
        }
    }

    public void writeDebug(String text) {
        this.data.setString("testString", text);
        this.data.saveChanges();
    }

    public boolean fillCard(TeamManager manager, BingoTeam team, TaskCard card) {
        return true;
    }

    public void saveCards(TeamManager manager, BingoGamemode mode, CardSize size) {
    }

    public void markCardEnded(boolean value) {
        this.data.setBoolean("ended", value);
        this.data.saveChanges();
    }
}
