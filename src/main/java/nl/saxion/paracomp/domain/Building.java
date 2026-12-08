package nl.saxion.paracomp.domain;

import java.util.ArrayList;
import java.util.UUID;

public class Building {

    private String name;
    private int rooms;
    private ArrayList<Reservation> reservations;

    public Building (String name, int rooms) {
        this.name = name;
        this.rooms = rooms;

        this.reservations = new ArrayList<>();
    }

    public Building (String name) {
        this.name = name;
        this.rooms = 7;

        this.reservations = new ArrayList<>();
    }


    public synchronized UUID createReservation (int rooms) {
        if (!isAvailable(rooms)) {
            return null;
        }

        Reservation newReservation = new Reservation(rooms);
        reservations.add(newReservation);

        return newReservation.getUUID();
    }

    private boolean isAvailable (int requestedRooms) {
        int totalRoomsBooked = 0;
        for (Reservation reservation: this.reservations) {
            totalRoomsBooked += reservation.getRoomsQuantity();
        }

        return requestedRooms > 0
                && requestedRooms <= this.rooms - totalRoomsBooked;
    }

    public synchronized boolean confirmReservation (UUID reservationId) {
        for (Reservation reservation: this.reservations) {
            if (reservation.getUUID().equals(reservationId)){
                reservation.confirmReservation();
                return true;
            }
        }

        return false;
    }

    public synchronized boolean cancelReservation (UUID reservationId) {
        for (Reservation reservation: this.reservations) {
            if (reservation.getUUID().equals(reservationId)){
                this.reservations.remove(reservation);
                return true;
            }
        }

        return false;
    }




    public String getName() {
        return name;
    }

    public int getRooms() {
        return rooms;
    }

    public ArrayList<Reservation> getReservations() {
        return reservations;
    }
}
