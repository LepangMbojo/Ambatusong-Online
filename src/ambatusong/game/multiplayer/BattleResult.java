package ambatusong.game.multiplayer;

/** Hasil akhir battle multiplayer. */
public record BattleResult(int myScore, String opponentName, int opponentScore) {

    public String verdict() {
        if (myScore > opponentScore) {
            return "SKOR KAMU LEBIH TINGGI!";
        }
        if (myScore < opponentScore) {
            return "SKOR LAWAN LEBIH TINGGI!";
        }
        return "SKOR SEMENTARA SAMA!";
    }
}
