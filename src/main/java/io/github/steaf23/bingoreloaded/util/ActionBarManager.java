package io.github.steaf23.bingoreloaded.util;

import io.github.steaf23.bingoreloaded.gameloop.BingoSession;
import java.util.Comparator;
import java.util.PriorityQueue;
import java.util.function.Function;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;

public class ActionBarManager {
    private final BingoSession session;
    private int tickCounter;
    private final PriorityQueue<ActionBarManager.ActionBarMessage> messages;

    public ActionBarManager(BingoSession session) {
        this.session = session;
        this.messages = new PriorityQueue<>(Comparator.comparingInt(b -> -b.priority));
    }

    public void requestMessage(Function<Player, Component> messageTemplate, int priority) {
        this.requestMessage(messageTemplate, priority, 0);
    }

    public void requestMessage(Function<Player, Component> messageTemplate, int priority, int lingerTime) {
        this.messages.add(new ActionBarManager.ActionBarMessage(messageTemplate, priority, lingerTime, this.tickCounter));
    }

    public void update() {
        ActionBarManager.ActionBarMessage topMessage = this.messages.peek();
        if (topMessage != null) {
            if (topMessage.insertionTime + topMessage.lingerTime <= this.tickCounter) {
                this.messages.poll();
            }

            ActionBarManager.ActionBarMessage messageToShow = topMessage;
            this.session
                .teamManager
                .getParticipants()
                .forEach(p -> p.sessionPlayer().ifPresent(player -> player.sendActionBar(messageToShow.messageTemplate.apply(player))));

            while (topMessage != null && topMessage.insertionTime + topMessage.lingerTime <= this.tickCounter) {
                this.messages.poll();
                topMessage = this.messages.peek();
            }

            this.tickCounter++;
        }
    }

    private static record ActionBarMessage(Function<Player, Component> messageTemplate, int priority, int lingerTime, int insertionTime) {
    }
}
