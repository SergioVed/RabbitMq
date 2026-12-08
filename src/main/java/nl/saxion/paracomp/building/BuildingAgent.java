package nl.saxion.paracomp.building;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.rabbitmq.client.AMQP;
import com.rabbitmq.client.Channel;
import com.rabbitmq.client.Connection;
import nl.saxion.paracomp.Constants;
import nl.saxion.paracomp.Utils;
import nl.saxion.paracomp.domain.Building;
import nl.saxion.paracomp.domain.Reservation;
import nl.saxion.paracomp.messages.building.BuildingBookingErrorResponse;
import nl.saxion.paracomp.messages.building.BuildingReservationResult;
import nl.saxion.paracomp.messages.rental.RentalBookingRequest;
import nl.saxion.paracomp.messages.building.BuildingBookingSuccessResponse;
import nl.saxion.paracomp.messages.rental.RentalManageReservationRequest;

import java.io.IOException;
import java.util.Scanner;
import java.util.Timer;
import java.util.TimerTask;
import java.util.UUID;
import java.util.logging.Logger;

public class BuildingAgent implements AutoCloseable{

    private final static Logger LOGGER = Logger.getLogger(BuildingAgent.class.getName());

    private Building building;
    private Connection connection;
    private Channel channel;
    private Timer scheduledTimer = new Timer();

    private String key;
    private String queue;
    private String manageReservationQueue;

    private ObjectMapper mapper;

    private final int roomQuantity = 3;
    private int roomsReserved = 0;

    static void main(String[] args) {
        String name = args.length > 0 ? args[0] : "building1";
        Scanner scanner = new Scanner(System.in);

        try(var buildingAgent = new BuildingAgent(name)){
            LOGGER.info("BuildingAgent '" + name + "' is running. Press Enter to exit...");

            if (scanner.hasNextLine()) {
                scanner.nextLine();
            }
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    public BuildingAgent() {
        this("building1");
    }

    public BuildingAgent(String name) {
        this.building = new Building(name);
        this.mapper = new ObjectMapper();

        try {
            setupRabbitMQ();
            sendHeartBeat();
            setupCreateBookingConsumer();
            setupManageReservationsConsumer();
        } catch (IOException e) {
            throw new RuntimeException();
        }

    }

    public Building getBuilding() {
        return this.building;
    }

    private void setupRabbitMQ() {
        try {
            connection = Utils.createConnection();
            this.channel = connection.createChannel();

            manageReservationQueue = channel.queueDeclare().getQueue();
            queue = channel.queueDeclare().getQueue();
            key = building.getName();

            channel.exchangeDeclare(Constants.BUILDING_COMMANDS_EXCHANGE, "direct");
            channel.exchangeDeclare(Constants.BUILDING_EVENTS_EXCHANGE, "fanout");
            channel.exchangeDeclare(Constants.BUILDING_RESERVATIONS_EXCHANGE, "fanout");

            channel.queueBind(manageReservationQueue, Constants.BUILDING_RESERVATIONS_EXCHANGE, "");
            channel.queueBind(queue, Constants.BUILDING_COMMANDS_EXCHANGE, building.getName());
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    private void sendHeartBeat () {
        final int period = 3000;

        scheduledTimer.scheduleAtFixedRate(new TimerTask() {
            @Override
            public void run() {
                try {
                    byte[] message = mapper.writeValueAsBytes(building.getName());

                    channel.basicPublish(Constants.BUILDING_EVENTS_EXCHANGE, "", null, message);
                } catch (IOException e) {
                    throw new RuntimeException(e);
                }
            }
        }, 0, period);

    }


    private void setupManageReservationsConsumer () throws IOException {
        channel.basicConsume(manageReservationQueue, true, (tag, delivery) -> {
            String type = delivery.getProperties().getType();
            RentalManageReservationRequest rentalManageReservationRequest = mapper.readValue(delivery.getBody(), RentalManageReservationRequest.class);

            manageReservation(type, rentalManageReservationRequest);
        }, (tag) -> {});
    }

    private void manageReservation (String type, RentalManageReservationRequest request) throws IOException {
        switch (type) {
            case Constants.CONFIRM_RESERVATION -> {
                if(building.confirmReservation(request.getReservationId())){
                    sendManageReservationResult(type, request, "Reservation confirmed!");
                }
            }

            case Constants.CANCEL_RESERVATION -> {
                if(building.cancelReservation(request.getReservationId())){
                    sendManageReservationResult(type, request, "Reservation canceled");
                }
            }
        }
    }

    private void sendManageReservationResult(String type, RentalManageReservationRequest request, String result) throws IOException {
        BuildingReservationResult buildingReservationResult = new BuildingReservationResult(request.getClientReplyKey(), result, request.getTimeoutId());

        AMQP.BasicProperties props = new AMQP.BasicProperties.Builder()
                .type(type)
                .contentType("text/plain")
                .build();

        byte[] message = mapper.writeValueAsBytes(buildingReservationResult);

        channel.basicPublish(Constants.BUILDING_COMMANDS_EXCHANGE, request.getAgentReplyKey(), props, message);
    }

    private void setupCreateBookingConsumer () throws IOException {
        channel.basicConsume(queue, true, (tag, delivery) -> {
            RentalBookingRequest buildingRequest = mapper.readValue(delivery.getBody(), RentalBookingRequest.class);
            int roomQuantity = buildingRequest.getRoomQuantity();

            UUID reservationId = building.createReservation(roomQuantity);
            if (reservationId == null) {
                BuildingBookingErrorResponse result = new BuildingBookingErrorResponse("Booking failed", buildingRequest.getClientReplyKey());
                sendBookingSuccessResult(result, Constants.BOOKING_ERROR, buildingRequest.getRentalReplyKey());
            } else {
                BuildingBookingSuccessResponse result = new BuildingBookingSuccessResponse(reservationId, buildingRequest.getClientReplyKey());
                sendBookingSuccessResult(result, Constants.BOOKING_SUCCESS, buildingRequest.getRentalReplyKey());
            }
        }, (tag) -> {});
    }

    private void sendBookingSuccessResult (Object response, String type, String rentalAgentKey) throws IOException {

        AMQP.BasicProperties props = new AMQP.BasicProperties.Builder()
                .type(type)
                .contentType("application/json")
                .build();

        byte[] message = mapper.writeValueAsBytes(response);
        channel.basicPublish(Constants.BUILDING_COMMANDS_EXCHANGE, rentalAgentKey, props, message);
    }

    @Override
    public void close() throws Exception{
        scheduledTimer.cancel();
        connection.close();
    }
}
