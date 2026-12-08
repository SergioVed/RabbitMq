package nl.saxion.paracomp.messages.rental;

import java.util.UUID;

public class RentalManageReservationRequest {

    private String agentReplyKey;
    private String clientReplyKey;
    private UUID reservationId;
    private UUID timeoutId;

    public RentalManageReservationRequest(){}
    public RentalManageReservationRequest (String agentReplyKey, UUID reservationId, String clientReplyKey, UUID timeoutId) {
        this.agentReplyKey = agentReplyKey;
        this.reservationId = reservationId;
        this.clientReplyKey = clientReplyKey;
        this.timeoutId = timeoutId;
    }

    public String getAgentReplyKey(){
        return this.agentReplyKey;
    }

    public UUID getReservationId(){
        return this.reservationId;
    }

    public String getClientReplyKey(){
        return this.clientReplyKey;
    }

    public UUID getTimeoutId() {
        return this.timeoutId;
    };

}
