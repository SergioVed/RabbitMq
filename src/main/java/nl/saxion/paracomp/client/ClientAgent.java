package nl.saxion.paracomp.client;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.rabbitmq.client.AMQP;
import com.rabbitmq.client.Channel;
import com.rabbitmq.client.Connection;
import nl.saxion.paracomp.Constants;
import nl.saxion.paracomp.Utils;
import nl.saxion.paracomp.messages.client.ClientBookingRequest;
import nl.saxion.paracomp.messages.client.ClientManageReservationRequest;

import java.io.Closeable;
import java.io.IOException;
import java.util.*;

public class ClientAgent implements Closeable {

    private final String name;
    private Connection connection;
    private Channel channel;

    private String queue;
    private String key;

    private ObjectMapper mapper;
    public ClientAgent(){
        this("client1");
    }

    public ClientAgent(String name) {
        this.name = name;
        this.mapper = new ObjectMapper();

        setupRabbitMQ();
        setupReplyConsumer();
        // TODO
    }

    public String getName() {
        return name;
    }

    private void setupRabbitMQ() {
        try {
            connection = Utils.createConnection();
            channel = connection.createChannel();

            channel.exchangeDeclare(Constants.GETTING_BUILDING_EXCHANGE, "direct");
            channel.exchangeDeclare(Constants.RENTAL_EXCHANGE, "direct");

            this.queue = channel.queueDeclare().getQueue();
            this.key = UUID.randomUUID().toString();

            channel.queueBind(this.queue, Constants.GETTING_BUILDING_EXCHANGE, this.key);
            channel.queueBind(this.queue, Constants.RENTAL_EXCHANGE, this.key);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    private void setupReplyConsumer () {
        try {
            channel.basicConsume(this.queue, true, (tag, delivery) -> {

                String type = delivery.getProperties().getType();

                switch (type) {
                    case Constants.GET_BUILDINGS_TYPE -> {
                        List<String> buildings = new ArrayList<>();
                        String message = new String(delivery.getBody());

                        buildings.addAll(Arrays.asList(message.split("\n")));

                        System.out.println();
                        System.out.println("Buildings: ");
                        for (String s: buildings) {
                            System.out.println("   " + s);
                        }
                    }

                    case Constants.BOOKING_SUCCESS -> {
                        String message = new String(delivery.getBody());
                        System.out.println("Your booking id: " + message);
                    }

                    case Constants.BOOKING_ERROR -> {
                        String message = new String(delivery.getBody());

                        System.out.println("Error: " + message);
                    }

                    case Constants.CONFIRM_RESERVATION, Constants.CANCEL_RESERVATION -> {
                        String message = new String(delivery.getBody());

                        System.out.println(message);
                    }
                }

            }, (tag) -> {});
        } catch (IOException e) {
            throw new RuntimeException();
        }
    }

    public void listBuildings () {
        try {
            // REQUEST BUILDINGS
            channel.basicPublish(Constants.GETTING_BUILDING_EXCHANGE, Constants.GET_BUILDINGS_KEY, null, key.getBytes());

        } catch (IOException e) {
            throw new RuntimeException();
        }
    }

    public void bookRoom (String buildingName, int roomQuantity) {
        try {
            // Request a booking
            ClientBookingRequest request = new ClientBookingRequest(buildingName, roomQuantity, this.key);
            byte[] message = mapper.writeValueAsBytes(request);

            AMQP.BasicProperties props = new AMQP.BasicProperties.Builder()
                    .type(Constants.CREATE_RESERVATION)
                    .contentType("text/plain")
                    .build();

            channel.basicPublish(Constants.RENTAL_EXCHANGE, Constants.BOOKING_KEY, props, message);
        } catch (IOException e) {
            throw new RuntimeException();
        }
    }

    public void manageReservations(String type, UUID reservationId) {
        try {
            ClientManageReservationRequest request = new ClientManageReservationRequest(this.key, reservationId);
            byte[] message = mapper.writeValueAsBytes(request);

            AMQP.BasicProperties props = new AMQP.BasicProperties.Builder()
                    .type(type)
                    .contentType("text/plain")
                    .build();

            channel.basicPublish(Constants.RENTAL_EXCHANGE, Constants.BOOKING_KEY,true, props, message);
        } catch (IOException e) {
            throw new RuntimeException();
        }
    }

    @Override
    public void close() {
        try {
            connection.close();
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

}
