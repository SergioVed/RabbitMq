package nl.saxion.paracomp.messages.client;

public class ClientBookingRequest {

    private String buildingName;
    private int roomQuantity;
    private String clientReplyKey;


    public ClientBookingRequest() {

    }

    public ClientBookingRequest(String buildingName, int roomQuantity, String clientReplyKey) {
        this.clientReplyKey = clientReplyKey;
        this.roomQuantity = roomQuantity;
        this.buildingName = buildingName;
    }


    public String getBuildingName() {
        return this.buildingName;
    }

    public int getRoomQuantity() {
        return this.roomQuantity;
    }

    public String getClientReplyKey() {
        return this.clientReplyKey;
    }
}
