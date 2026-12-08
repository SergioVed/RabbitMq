package nl.saxion.paracomp.messages.rental;

public class RentalBookingRequest {

    private String rentalReplyKey;
    private String clientReplyKey;
    private int roomQuantity;


    public RentalBookingRequest() {

    }

    public RentalBookingRequest(String rentalAgentKey, int roomQuantity, String clientReplyKey) {
        this.rentalReplyKey = rentalAgentKey;
        this.clientReplyKey = clientReplyKey;
        this.roomQuantity = roomQuantity;
    }



    public String getRentalReplyKey() {
        return this.rentalReplyKey;
    }

    public int getRoomQuantity() {
        return this.roomQuantity;
    }

    public String getClientReplyKey() {
        return this.clientReplyKey;
    }
}
