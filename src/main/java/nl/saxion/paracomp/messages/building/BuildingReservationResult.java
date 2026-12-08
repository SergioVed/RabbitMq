package nl.saxion.paracomp.messages.building;

import java.util.UUID;

public class BuildingReservationResult {
    private String clientReplyKey;
    private String result;
    private UUID timeoutId;

    public BuildingReservationResult (){}
    public BuildingReservationResult (String clientReplyKey, String result, UUID timeoutId) {
        this.result = result;
        this.clientReplyKey = clientReplyKey;
        this.timeoutId = timeoutId;
    }

    public String getClientReplyKey () {
        return this.clientReplyKey;
    }

    public String getResult(){
        return this.result;
    }

    public UUID getTimeoutId(){
        return this.timeoutId;
    }
}
