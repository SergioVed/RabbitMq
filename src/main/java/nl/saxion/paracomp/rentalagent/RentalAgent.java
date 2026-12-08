package nl.saxion.paracomp.rentalagent;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.rabbitmq.client.AMQP;
import com.rabbitmq.client.Channel;
import com.rabbitmq.client.Connection;
import nl.saxion.paracomp.Constants;
import nl.saxion.paracomp.Utils;
import nl.saxion.paracomp.messages.building.BuildingBookingErrorResponse;
import nl.saxion.paracomp.messages.building.BuildingReservationResult;
import nl.saxion.paracomp.messages.rental.RentalBookingRequest;
import nl.saxion.paracomp.messages.building.BuildingBookingSuccessResponse;
import nl.saxion.paracomp.messages.client.ClientBookingRequest;
import nl.saxion.paracomp.messages.client.ClientManageReservationRequest;
import nl.saxion.paracomp.messages.rental.RentalManageReservationRequest;

import java.io.IOException;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Logger;

public class RentalAgent implements AutoCloseable{

    private final static Logger LOGGER = Logger.getLogger(RentalAgent.class.getName());

    private final String name;
    private Connection connection;
    private Channel channel;

    private ConcurrentHashMap<UUID, TimerTask> timeouts = new ConcurrentHashMap<>();
    private Timer timer = new Timer();

    private ObjectMapper mapper;
    private Map<String, Long> buildingsMap;

    private String key;
    private String queue;
    private String heartbeatQueue;

    static void main(String[] args) {
        String name = args.length > 0 ? args[0] : "rentalagent1";
        Scanner scanner = new Scanner(System.in);

        try(var rentalAgent = new RentalAgent(name)){
            LOGGER.info("RentalAgent '" + name + "' is running. Press Enter to exit...");

            if (scanner.hasNextLine()) {
                scanner.nextLine();
            }
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    public RentalAgent() {
        this("rentalagent1");
    }
    public RentalAgent(String name) {
        this.name = name;
        this.buildingsMap = new HashMap<>();
        this.mapper = new ObjectMapper();

        try {
            setupRabbitMQ();
            setupConsumers();
        } catch (IOException e){
            throw new RuntimeException();
        }
    }

    public String getName() {
        return name;
    }

    private void setupRabbitMQ() {
        try {
            connection = Utils.createConnection();
            channel = connection.createChannel();

            key = UUID.randomUUID().toString();

            declareExchanges();
            queueDeclareAndBind();
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    @Override
    public void close() throws Exception{
        timer.cancel();
        connection.close();
    }

    private void declareExchanges () throws IOException {
        channel.exchangeDeclare(Constants.GETTING_BUILDING_EXCHANGE, "direct");
        channel.exchangeDeclare(Constants.BUILDING_EVENTS_EXCHANGE, "fanout");
        channel.exchangeDeclare(Constants.BUILDING_RESERVATIONS_EXCHANGE, "fanout");
        channel.exchangeDeclare(Constants.BUILDING_COMMANDS_EXCHANGE, "direct");
        channel.exchangeDeclare(Constants.RENTAL_EXCHANGE, "direct");
    }

    private void queueDeclareAndBind () throws IOException {
        queue = channel.queueDeclare().getQueue();
        heartbeatQueue = channel.queueDeclare().getQueue();

        channel.queueDeclare(Constants.GETTING_BUILDING_QUEUE, true, false, false, null);
        channel.queueDeclare(Constants.BOOKING_QUEUE, true, false, false, null);

        channel.queueBind(heartbeatQueue, Constants.BUILDING_EVENTS_EXCHANGE, "");
        channel.queueBind(Constants.GETTING_BUILDING_QUEUE, Constants.GETTING_BUILDING_EXCHANGE, Constants.GET_BUILDINGS_KEY);
        channel.queueBind(Constants.BOOKING_QUEUE, Constants.RENTAL_EXCHANGE, Constants.BOOKING_KEY);
        channel.queueBind(queue, Constants.BUILDING_COMMANDS_EXCHANGE, key);
    }

    private void setupConsumers () throws IOException {
        setupHeartBeatConsumer();

        setupGettingBuildingConsumer();
        setupBookingRequestsConsumer();
        setupBuildingBookingResultConsumer();
    }

    private void setupHeartBeatConsumer () throws IOException {
        channel.basicConsume(heartbeatQueue, true, (tag, delivery) -> {
            String buildingName = mapper.readValue(delivery.getBody(), String.class);

            this.buildingsMap.put(buildingName, System.currentTimeMillis());

            System.out.println(buildingName + " is registered in RentalAgent");
        }, (tag) -> {});
    }

    private void setupGettingBuildingConsumer () throws IOException {
        channel.basicConsume(Constants.GETTING_BUILDING_QUEUE, true, (tag, delivery) -> {
            this.buildingsMap.entrySet().removeIf((enty) -> System.currentTimeMillis() - enty.getValue() >= 5000);

            String clientsKey = new String(delivery.getBody());
            sendBuildings(clientsKey);
        }, (tag) -> {});
    }

    private void sendBuildings (String clientsKey) throws IOException {
        String message = String.join("\n", buildingsMap.keySet());

        AMQP.BasicProperties props = new AMQP.BasicProperties.Builder()
                .type(Constants.GET_BUILDINGS_TYPE)
                .contentType("application/json")
                .build();

        channel.basicPublish(Constants.GETTING_BUILDING_EXCHANGE, clientsKey, props, message.getBytes());
    }

    private void setupBookingRequestsConsumer () throws IOException {
        channel.basicConsume(Constants.BOOKING_QUEUE, true, (tag, delivery) -> {
            String type = delivery.getProperties().getType();
            switch (type) {
                case Constants.CREATE_RESERVATION -> {
                    ClientBookingRequest request = mapper.readValue(delivery.getBody(), ClientBookingRequest.class);

                    Long lastSeen = buildingsMap.get(request.getBuildingName());
                    if (lastSeen == null || System.currentTimeMillis() - lastSeen >= 10000) {
                        sendBookingResult("There is no building with provided name", Constants.BOOKING_ERROR, request.getClientReplyKey());
                    }

                    sendBookingRequest(request);
                }

                case Constants.CONFIRM_RESERVATION, Constants.CANCEL_RESERVATION -> {
                    ClientManageReservationRequest request = mapper.readValue(delivery.getBody(), ClientManageReservationRequest.class);
                    sendManageReservationRequest(request, type);
                }
            }

        }, (tag) -> {});
    }

    private void sendBookingRequest (ClientBookingRequest request) throws IOException {
        RentalBookingRequest buildingRequest = new RentalBookingRequest(this.key, request.getRoomQuantity(), request.getClientReplyKey());
        byte[] message = mapper.writeValueAsBytes(buildingRequest);

        channel.basicPublish(Constants.BUILDING_COMMANDS_EXCHANGE, request.getBuildingName(), null, message);
    }

    private void sendManageReservationRequest (ClientManageReservationRequest request, String type) throws IOException {
        UUID timeoutId = UUID.randomUUID();

        RentalManageReservationRequest rentalManageReservationRequest = new RentalManageReservationRequest(
                this.key,
                request.getReservationId(),
                request.getClientReplyKey(),
                timeoutId
        );

        byte[] message = mapper.writeValueAsBytes(rentalManageReservationRequest);

        AMQP.BasicProperties props = new AMQP.BasicProperties.Builder()
                .type(type)
                .contentType("text/plain")
                .build();

        TimerTask task = new TimerTask() {
            @Override
            public void run() {
                if (timeouts.remove(timeoutId, this)) {
                    try {
                        sendBookingResult("No reservation found to manage", Constants.BOOKING_ERROR, rentalManageReservationRequest.getClientReplyKey());
                    } catch (IOException e) {
                        LOGGER.warning("Could not send timeout error: " + e.getMessage());
                    }
                }
            }
        };
        timeouts.put(timeoutId,  task);
        timer.schedule(task, 5000);

        channel.basicPublish(Constants.BUILDING_RESERVATIONS_EXCHANGE, "", props, message);
    }

    private void setupBuildingBookingResultConsumer () throws IOException {
        channel.basicConsume(queue, true, (tag, delivery) -> {

            String type = delivery.getProperties().getType();

            switch (type) {
                case Constants.BOOKING_SUCCESS -> {
                    BuildingBookingSuccessResponse response = mapper.readValue(
                            delivery.getBody(),
                            BuildingBookingSuccessResponse.class
                    );

                    String message = response.getId().toString();
                    sendBookingResult(message, type, response.getClientReplyKey());
                }

                case Constants.BOOKING_ERROR -> {
                    BuildingBookingErrorResponse response = mapper.readValue(
                           delivery.getBody(),
                           BuildingBookingErrorResponse.class
                    );

                    String message = response.getError();
                    sendBookingResult(message, type, response.getClientReplyKey());
                }

                case Constants.CONFIRM_RESERVATION, Constants.CANCEL_RESERVATION -> {
                    BuildingReservationResult buildingReservationResult = mapper.readValue(
                            delivery.getBody(),
                            BuildingReservationResult.class
                    );

                    timeouts.remove(buildingReservationResult.getTimeoutId());

                    String message = buildingReservationResult.getResult();
                    sendBookingResult(message, type, buildingReservationResult.getClientReplyKey());
                }

            }

        }, (tag) -> {});
    }

    private void sendBookingResult (String message, String type, String clientReplyKey) throws IOException {
        AMQP.BasicProperties props = new AMQP.BasicProperties.Builder()
                .type(type)
                .contentType("application/json")
                .build();

        channel.basicPublish(Constants.RENTAL_EXCHANGE, clientReplyKey, props, message.getBytes());
    }
}
