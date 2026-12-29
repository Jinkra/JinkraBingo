package io.github.steaf23.bingoreloaded.event;

import io.github.steaf23.bingoreloaded.event.core.BingoEvent;
import io.github.steaf23.bingoreloaded.gameloop.BingoSession;

public class BingoStartedEvent extends BingoEvent {
    public BingoStartedEvent(BingoSession session) {
        super(session);
    }
}
