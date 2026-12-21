package ambatusong.game.multiplayer;

import ambatusong.game.PlayStats;

public record BattleResult(
        String playerName,
        int playerScore,
        PlayStats playerStats,
        String opponentName,
        int opponentScore,
        boolean opponentScoreFinal,
        boolean opponentLeft
) {

    public enum Outcome {
        WIN, LOSE, DRAW
    }

    // lawan keluar duluan dihitung kita menang
    public Outcome outcome() {
        if (opponentLeft || playerScore > opponentScore) {
            return Outcome.WIN;
        }
        if (playerScore < opponentScore) {
            return Outcome.LOSE;
        }
        return Outcome.DRAW;
    }

    public String headline() {
        return switch (outcome()) {
            case WIN -> "KAMU MENANG!";
            case LOSE -> "KAMU KALAH";
            case DRAW -> "SERI!";
        };
    }

    public String remark() {
        if (opponentLeft) {
            return opponentName + " meninggalkan pertandingan.";
        }
        if (!opponentScoreFinal) {
            return "Skor akhir lawan tidak diterima, dipakai skor terakhirnya.";
        }
        return "";
    }
}
