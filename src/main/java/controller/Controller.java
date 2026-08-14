package controller;
 
import java.util.List;

import java.util.Map;
 
import dto.DeviceTokenRequest;

import dto.ETARequest;

import dto.ETAResponse;
 
import jakarta.ws.rs.Consumes;

import jakarta.ws.rs.GET;

import jakarta.ws.rs.POST;

import jakarta.ws.rs.Path;

import jakarta.ws.rs.Produces;

import jakarta.ws.rs.QueryParam;

import jakarta.ws.rs.core.MediaType;

import jakarta.ws.rs.core.Response;
 
import model.DeviceToken;
 
import service.ETAService;

import service.DeviceTokenService;

import service.BusNotificationService;
 
import repository.DeviceTokenRepository;
 
@Path("/bus")

@Produces(MediaType.APPLICATION_JSON)

public class Controller {
 
    private final ETAService etaService =

            new ETAService();
 
    private final DeviceTokenService deviceTokenService =

            new DeviceTokenService();
 
    private final DeviceTokenRepository deviceTokenRepository =

            new DeviceTokenRepository();
 
    private final BusNotificationService busNotificationService =

            new BusNotificationService();
 
    @GET

    @Path("/stops")

    public Response searchStops(

            @QueryParam("query") String query) {
 
        try {
 
            System.out.println("=================================");

            System.out.println("GET /bus/stops");

            System.out.println("Query : " + query);

            System.out.println("=================================");
 
            if (query == null || query.trim().isEmpty()) {
 
                return Response.status(

                        Response.Status.BAD_REQUEST

                ).entity(

                        Map.of(

                                "error",

                                "Query is required"

                        )

                ).build();

            }
 
            List<String> stops =

                    etaService.searchStops(query);
 
            System.out.println(

                    "Stops found : " + stops.size()

            );
 
            return Response.ok(stops).build();
 
        } catch (Exception e) {
 
            System.err.println(

                    "ERROR IN GET /bus/stops"

            );
 
            e.printStackTrace();
 
            return Response.status(

                    Response.Status.INTERNAL_SERVER_ERROR

            ).entity(

                    Map.of(

                            "error",

                            e.getMessage() != null

                                    ? e.getMessage()

                                    : "Internal server error"

                    )

            ).build();

        }

    }
 
    @POST

    @Path("/search")

    @Consumes(MediaType.APPLICATION_JSON)

    public Response searchBus(

            ETARequest request) {
 
        try {
 
            System.out.println("=================================");

            System.out.println("POST /bus/search");

            System.out.println("=================================");
 
            if (request == null) {
 
                return Response.status(

                        Response.Status.BAD_REQUEST

                ).entity(

                        Map.of(

                                "error",

                                "Request body is required"

                        )

                ).build();

            }
 
            System.out.println(

                    "Boarding Stop    : "

                            + request.getBoardingStop()

            );
 
            System.out.println(

                    "Destination Stop : "

                            + request.getDestinationStop()

            );
 
            System.out.println(

                    "Travel Time      : "

                            + request.getTravelTime()

            );
 
            if (request.getBoardingStop() == null ||

                    request.getBoardingStop().trim().isEmpty()) {
 
                return Response.status(

                        Response.Status.BAD_REQUEST

                ).entity(

                        Map.of(

                                "error",

                                "Boarding stop is required"

                        )

                ).build();

            }
 
            if (request.getDestinationStop() == null ||

                    request.getDestinationStop().trim().isEmpty()) {
 
                return Response.status(

                        Response.Status.BAD_REQUEST

                ).entity(

                        Map.of(

                                "error",

                                "Destination stop is required"

                        )

                ).build();

            }
 
            List<ETAResponse> responses =

                    etaService.searchBus(request);
 
            System.out.println(

                    "Bus responses : "

                            + responses.size()

            );
 
            System.out.println(

                    "================================="

            );
 
            return Response.ok(responses).build();
 
        } catch (IllegalArgumentException e) {
 
            System.err.println(

                    "INVALID REQUEST IN POST /bus/search"

            );
 
            e.printStackTrace();
 
            return Response.status(

                    Response.Status.BAD_REQUEST

            ).entity(

                    Map.of(

                            "error",

                            e.getMessage() != null

                                    ? e.getMessage()

                                    : "Invalid request"

                    )

            ).build();
 
        } catch (Exception e) {
 
            System.err.println(

                    "ERROR IN POST /bus/search"

            );
 
            e.printStackTrace();
 
            return Response.status(

                    Response.Status.INTERNAL_SERVER_ERROR

            ).entity(

                    Map.of(

                            "error",

                            e.getMessage() != null

                                    ? e.getMessage()

                                    : "Internal server error"

                    )

            ).build();

        }

    }
 
    @POST

    @Path("/device/register")

    @Consumes(MediaType.APPLICATION_JSON)

    public Response registerDevice(

            DeviceTokenRequest request) {
 
        try {
 
            System.out.println("=================================");

            System.out.println("POST /bus/device/register");

            System.out.println("=================================");
 
            if (request == null) {
 
                return Response.status(

                        Response.Status.BAD_REQUEST

                ).entity(

                        Map.of(

                                "error",

                                "Request body is required"

                        )

                ).build();

            }
 
            if (request.getDeviceToken() == null ||

                    request.getDeviceToken().trim().isEmpty()) {
 
                return Response.status(

                        Response.Status.BAD_REQUEST

                ).entity(

                        Map.of(

                                "error",

                                "Device token is required"

                        )

                ).build();

            }
 
            if (request.getBusId() == null ||

                    request.getBusId().trim().isEmpty()) {
 
                return Response.status(

                        Response.Status.BAD_REQUEST

                ).entity(

                        Map.of(

                                "error",

                                "Bus ID is required"

                        )

                ).build();

            }
 
            if (request.getBoardingStop() == null ||

                    request.getBoardingStop().trim().isEmpty()) {
 
                return Response.status(

                        Response.Status.BAD_REQUEST

                ).entity(

                        Map.of(

                                "error",

                                "Boarding stop is required"

                        )

                ).build();

            }
 
            if (request.getDestinationStop() == null ||

                    request.getDestinationStop().trim().isEmpty()) {
 
                return Response.status(

                        Response.Status.BAD_REQUEST

                ).entity(

                        Map.of(

                                "error",

                                "Destination stop is required"

                        )

                ).build();

            }
 
            DeviceToken token =

                    new DeviceToken();
 
            token.setDeviceToken(

                    request.getDeviceToken().trim()

            );
 
            token.setBusId(

                    request.getBusId().trim()

            );
 
            token.setBoardingStop(

                    request.getBoardingStop().trim()

            );
 
            token.setDestinationStop(

                    request.getDestinationStop().trim()

            );
 
            token.setActive(true);
 
            token.setCompleted(false);
 
            deviceTokenRepository.save(token);
 
            System.out.println(

                    "Device registered for bus: "

                            + request.getBusId()

            );
 
            return Response.ok(

                    Map.of(

                            "message",

                            "Bus notification subscription received successfully",
 
                            "busId",

                            token.getBusId(),
 
                            "boardingStop",

                            token.getBoardingStop(),
 
                            "destinationStop",

                            token.getDestinationStop()

                    )

            ).build();
 
        } catch (Exception e) {
 
            System.err.println(

                    "ERROR IN POST /bus/device/register"

            );
 
            e.printStackTrace();
 
            return Response.status(

                    Response.Status.INTERNAL_SERVER_ERROR

            ).entity(

                    Map.of(

                            "error",

                            e.getMessage() != null

                                    ? e.getMessage()

                                    : "Internal server error"

                    )

            ).build();

        }

    }
 
    @POST

    @Path("/notification/test")

    @Consumes(MediaType.APPLICATION_JSON)

    public Response testNotification(

            Map<String, String> request) {
 
        try {
 
            System.out.println("=================================");

            System.out.println("POST /bus/notification/test");

            System.out.println("=================================");
 
            if (request == null) {
 
                return Response.status(

                        Response.Status.BAD_REQUEST

                ).entity(

                        Map.of(

                                "error",

                                "Request body is required"

                        )

                ).build();

            }
 
            String busId =

                    request.get("busId");
 
            if (busId == null ||

                    busId.trim().isEmpty()) {
 
                return Response.status(

                        Response.Status.BAD_REQUEST

                ).entity(

                        Map.of(

                                "error",

                                "Bus ID is required"

                        )

                ).build();

            }
 
            busId = busId.trim();
 
            System.out.println(

                    "Testing notification for bus: "

                            + busId

            );
 
            busNotificationService.notifyBusPassengers(

                    busId,

                    "Smart Bus Tracker",

                    "This is a test notification for your bus."

            );
 
            System.out.println(

                    "Test notification triggered for bus: "

                            + busId

            );
 
            return Response.ok(

                    Map.of(

                            "message",

                            "Test notification triggered successfully",
 
                            "busId",

                            busId

                    )

            ).build();
 
        } catch (Exception e) {
 
            System.err.println(

                    "ERROR IN POST /bus/notification/test"

            );
 
            e.printStackTrace();
 
            return Response.status(

                    Response.Status.INTERNAL_SERVER_ERROR

            ).entity(

                    Map.of(

                            "error",

                            e.getMessage() != null

                                    ? e.getMessage()

                                    : "Internal server error"

                    )

            ).build();

        }

    }

}
 
  
 