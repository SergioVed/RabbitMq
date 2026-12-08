package nl.saxion.paracomp.messages.building;

import java.util.UUID;

public class BuildingBookingErrorResponse {

    private String error;
    private String clientReplyKey;

    public BuildingBookingErrorResponse() {

    }

    public BuildingBookingErrorResponse(String error, String clientReplyKey) {
        this.clientReplyKey = clientReplyKey;
        this.error = error;
    }

    public String getError() {
        return this.error;
    }

    public String getClientReplyKey() {
        return this.clientReplyKey;
    }
}
