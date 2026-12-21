package ambatusong.service;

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
