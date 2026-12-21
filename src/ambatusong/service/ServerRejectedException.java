package ambatusong.service;

/** Server membalas, tetapi menolak permintaan. Pesan berisi balasan server. */
public class ServerRejectedException extends Exception {

    private final String response;

    public ServerRejectedException(String response) {
        super(response);
        this.response = response;
    }

    public String getResponse() {
        return response;
    }
}
