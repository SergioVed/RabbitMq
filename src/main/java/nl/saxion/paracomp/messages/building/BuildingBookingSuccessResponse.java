package nl.saxion.paracomp.messages.building;

import java.util.UUID;

public class BuildingBookingSuccessResponse {

    private UUID id;
    private String clientReplyKey;

    public BuildingBookingSuccessResponse() {

    }

    public BuildingBookingSuccessResponse(UUID id, String clientReplyKey) {
        this.clientReplyKey = clientReplyKey;
        this.id = id;
    }

    public UUID getId() {
        return id;
    }

    public String getClientReplyKey() {
        return clientReplyKey;
    }
}
