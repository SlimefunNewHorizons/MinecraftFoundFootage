package com.sp.world.fun;

/**
 * Who in Level FUN has no business outside the lobby: someone back from a disconnect or a server restart, out of a
 * round that went on or ended without them, standing in the maze, a slide tube or over the cleared void.
 */
public final class FunLobbySweep {
    private FunLobbySweep() {}

    /**
     * @param spectatorOrCreative left alone: admins and the SkinWalker's captured
     * @param funDead             watching a teammate until the round ends
     * @param canSlide            playing the running round, alive
     * @param riding              on a slide right now
     */
    public static boolean sendToLobby(boolean spectatorOrCreative, boolean funDead, boolean canSlide, boolean riding, boolean inLobby) {
        return !spectatorOrCreative && !funDead && !canSlide && !riding && !inLobby;
    }
}
