package nl.saxion.paracomp.messages.client;

import java.util.UUID;

public class ClientManageReservationRequest {

    private String clientReplyKey;
    private UUID reservationId;

    public ClientManageReservationRequest () {}
    public ClientManageReservationRequest (String clientReplyKey, UUID reservationId) {
        this.reservationId = reservationId;
        this.clientReplyKey = clientReplyKey;
    }

    public UUID getReservationId () {
        return this.reservationId;
    }

    public String getClientReplyKey () {
        return this.clientReplyKey;
    }
}