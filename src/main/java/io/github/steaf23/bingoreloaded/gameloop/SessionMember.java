package io.github.steaf23.bingoreloaded.gameloop;

import org.checkerframework.checker.nullness.qual.Nullable;

public interface SessionMember {
    @Nullable
    BingoSession getSession();

    void setup();
}
