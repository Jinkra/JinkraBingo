package io.github.steaf23.bingoreloaded.settings;

import io.github.steaf23.bingoreloaded.cards.CardSize;
import io.github.steaf23.bingoreloaded.data.BingoSettingsData;
import io.github.steaf23.bingoreloaded.event.BingoSettingsUpdatedEvent;
import io.github.steaf23.bingoreloaded.gameloop.BingoSession;
import io.github.steaf23.bingoreloaded.gameloop.vote.VoteTicket;
import io.github.steaf23.bingoreloaded.gui.inventory.EffectOptionFlags;
import io.github.steaf23.playerdisplay.util.ConsoleMessenger;
import java.util.EnumSet;
import java.util.Objects;
import org.bukkit.Bukkit;

public class BingoSettingsBuilder {
    private final BingoSession session;
    private String card;
    private BingoGamemode mode;
    private CardSize cardSize;
    private int cardSeed;
    private PlayerKit kit;
    private EnumSet<EffectOptionFlags> effects;
    private int maxTeamSize;
    private BingoSettings.CountdownType countdownType;
    private int countdownGameDuration;
    private int hotswapGoal;
    private boolean expireHotswapTasks;
    private int completeGoal;
    private boolean differentCardPerTeam;
    private int winScore;
    private int lineGoal;

    public BingoSettingsBuilder(BingoSession session) {
        this.session = session;
        BingoSettings def = new BingoSettingsData().getDefaultSettings();
        if (def == null) {
            ConsoleMessenger.error(
                "Could not find default settings, make sure you have at least 1 existing settings preset and its set to be the default settings!"
            );
        } else {
            this.card = def.card();
            this.mode = def.mode();
            this.cardSize = def.size();
            this.cardSeed = def.seed();
            this.kit = def.kit();
            this.effects = EnumSet.copyOf(def.effects());
            this.maxTeamSize = def.maxTeamSize();
            this.countdownGameDuration = def.countdownDuration();
            this.countdownType = def.countdownType();
            this.hotswapGoal = def.hotswapGoal();
            this.expireHotswapTasks = def.expireHotswapTasks();
            this.completeGoal = def.completeGoal();
            this.differentCardPerTeam = def.differentCardPerTeam();
            this.winScore = def.winScore();
            this.lineGoal = def.lineGoal();
        }
    }

    public void fromOther(BingoSettings settings) {
        this.card = settings.card();
        this.mode = settings.mode();
        this.cardSize = settings.size();
        this.cardSeed = settings.seed();
        this.kit = settings.kit();
        this.effects = EnumSet.copyOf(settings.effects());
        this.maxTeamSize = settings.maxTeamSize();
        this.countdownGameDuration = settings.countdownDuration();
        this.countdownType = settings.countdownType();
        this.hotswapGoal = settings.hotswapGoal();
        this.expireHotswapTasks = settings.expireHotswapTasks();
        this.completeGoal = settings.completeGoal();
        this.differentCardPerTeam = settings.differentCardPerTeam();
        this.winScore = settings.winScore();
        this.lineGoal = settings.lineGoal();
        this.settingsUpdated();
    }

    public BingoSettingsBuilder applyVoteResult(VoteTicket voteResult) {
        BingoSettingsBuilder resultBuilder = new BingoSettingsBuilder(this.session);
        resultBuilder.fromOther(this.view());
        BingoGamemode newMode = VoteTicket.CATEGORY_GAMEMODE.getValidResultOrNull(voteResult);
        if (newMode != null) {
            resultBuilder.mode = newMode;
        }

        PlayerKit newKit = VoteTicket.CATEGORY_KIT.getValidResultOrNull(voteResult);
        if (newKit != null) {
            resultBuilder.kit = newKit;
        }

        String newCard = VoteTicket.CATEGORY_CARD.getValidResultOrNull(voteResult);
        if (newCard != null) {
            resultBuilder.card = newCard;
        }

        CardSize newCardsize = VoteTicket.CATEGORY_CARDSIZE.getValidResultOrNull(voteResult);
        if (newCardsize != null) {
            resultBuilder.cardSize = newCardsize;
        }

        return resultBuilder;
    }

    public BingoSettingsBuilder card(String card) {
        if (!Objects.equals(this.card, card)) {
            this.card = card;
            this.settingsUpdated();
        }

        return this;
    }

    public BingoSettingsBuilder mode(BingoGamemode mode) {
        if (this.mode != mode) {
            this.mode = mode;
            this.settingsUpdated();
        }

        return this;
    }

    public BingoSettingsBuilder cardSize(CardSize cardSize) {
        if (this.cardSize != cardSize) {
            this.cardSize = cardSize;
            this.completeGoal = cardSize.fullCardSize;
            this.settingsUpdated();
        }

        return this;
    }

    public BingoSettingsBuilder cardSeed(int cardSeed) {
        if (this.cardSeed != cardSeed) {
            this.cardSeed = cardSeed;
            this.settingsUpdated();
        }

        return this;
    }

    public BingoSettingsBuilder kit(PlayerKit kit) {
        if (this.kit != kit) {
            this.kit = kit;
            this.settingsUpdated();
        }

        return this;
    }

    public BingoSettingsBuilder effects(EnumSet<EffectOptionFlags> effects) {
        this.effects = EnumSet.copyOf(effects);
        this.settingsUpdated();
        return this;
    }

    public BingoSettingsBuilder toggleEffect(EffectOptionFlags effect, boolean enable) {
        if (enable) {
            this.effects.add(effect);
        } else {
            this.effects.remove(effect);
        }

        this.settingsUpdated();
        return this;
    }

    public BingoSettingsBuilder maxTeamSize(int maxTeamSize) {
        if (this.maxTeamSize != maxTeamSize) {
            this.maxTeamSize = maxTeamSize;
            this.settingsUpdated();
        }

        return this;
    }

    public BingoSettingsBuilder countdownType(BingoSettings.CountdownType countdownType) {
        if (this.countdownType != countdownType) {
            this.countdownType = countdownType;
            this.settingsUpdated();
        }

        return this;
    }

    public BingoSettingsBuilder countdownGameDuration(int countdownGameDuration) {
        if (this.countdownGameDuration != countdownGameDuration) {
            this.countdownGameDuration = countdownGameDuration;
            this.settingsUpdated();
        }

        return this;
    }

    public BingoSettingsBuilder expireHotswapTasks(boolean expireHotswapTasks) {
        if (this.expireHotswapTasks != expireHotswapTasks) {
            this.expireHotswapTasks = expireHotswapTasks;
            this.settingsUpdated();
        }

        return this;
    }

    public BingoSettingsBuilder hotswapGoal(int hotswapGoal) {
        if (this.hotswapGoal != hotswapGoal) {
            this.hotswapGoal = hotswapGoal;
            this.settingsUpdated();
        }

        return this;
    }

    public BingoSettingsBuilder completeGoal(int completeGoal) {
        if (this.completeGoal != completeGoal) {
            this.completeGoal = Math.min(completeGoal, this.cardSize.fullCardSize);
            this.settingsUpdated();
        }

        return this;
    }

    public BingoSettingsBuilder differentCardPerTeam(boolean value) {
        if (this.differentCardPerTeam != value) {
            this.differentCardPerTeam = value;
            this.settingsUpdated();
        }

        return this;
    }

    /** 比分模式先到多少分获胜。 */
    public BingoSettingsBuilder winScore(int winScore) {
        int value = Math.max(1, winScore);
        if (this.winScore != value) {
            this.winScore = value;
            this.settingsUpdated();
        }

        return this;
    }

    /** 连线模式先连成几条线获胜。 */
    public BingoSettingsBuilder lineGoal(int lineGoal) {
        int value = Math.max(1, lineGoal);
        if (this.lineGoal != value) {
            this.lineGoal = value;
            this.settingsUpdated();
        }

        return this;
    }

    public BingoSettings view() {
        return new BingoSettings(
            this.card,
            this.mode,
            this.cardSize,
            this.cardSeed,
            this.kit,
            EnumSet.copyOf(this.effects),
            this.maxTeamSize,
            this.countdownType,
            this.countdownGameDuration,
            this.hotswapGoal,
            this.expireHotswapTasks,
            this.completeGoal,
            this.differentCardPerTeam,
            this.winScore,
            this.lineGoal
        );
    }

    public void settingsUpdated() {
        BingoSettingsUpdatedEvent event = new BingoSettingsUpdatedEvent(this.view(), this.session);
        Bukkit.getPluginManager().callEvent(event);
    }
}
