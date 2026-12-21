package ambatusong.game.multiplayer;

public enum BattlePhase {
    CONNECTING,
    WAITING_OPPONENT,
    COUNTDOWN,
    PLAYING,
    WAITING_RESULT,
    FINISHED,
    FAILED;

    public boolean isLive() {
        return this == COUNTDOWN || this == PLAYING || this == WAITING_RESULT;
    }

    public boolean isOver() {
        return this == FINISHED || this == FAILED;
    }
}
