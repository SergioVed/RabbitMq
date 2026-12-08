package nl.saxion.paracomp.domain;

import java.util.UUID;

public class Reservation {

    private UUID id;
    private ReservationStatus status;
    private int roomsQuantity;

    public Reservation (int roomQuantity) {
        this.id = UUID.randomUUID();
        this.status = ReservationStatus.PENDING;
        this.roomsQuantity = roomQuantity;
    }

    public UUID getUUID() {
        return id;
    }

    public int getRoomsQuantity() {
        return roomsQuantity;
    }

    public ReservationStatus getReservationStatus (){
        return this.status;
    }

    public void confirmReservation () {
        this.status = ReservationStatus.CONFIRMED;
    }
}
