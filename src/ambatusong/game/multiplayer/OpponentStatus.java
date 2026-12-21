package ambatusong.game.multiplayer;

public enum OpponentStatus {
    UNKNOWN("MENUNGGU"),
    ONLINE("ONLINE"),
    LAGGING("SINYAL LEMAH"),
    LOST("TERPUTUS"),
    FINISHED("SELESAI"),
    LEFT("KELUAR");

    private final String label;

    OpponentStatus(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }
}
