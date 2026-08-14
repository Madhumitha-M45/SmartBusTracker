package service;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

import dto.ETARequest;
import dto.ETAResponse;
import dto.RouteStopDetailDTO;

import model.BusLocation;
import model.Route;
import model.RouteStop;
import model.Stop;

import repository.BusLocationRepository;
import repository.RouteRepository;
import repository.RouteStopRepository;
import repository.StopRepository;

public class ETAService {

    private final StopRepository stopRepository;
    private final RouteRepository routeRepository;
    private final RouteStopRepository routeStopRepository;
    private final BusLocationRepository busLocationRepository;
    private final ETANotificationService etaNotificationService =
            new ETANotificationService();

    public ETAService() {
        this.stopRepository = new StopRepository();
        this.routeRepository = new RouteRepository();
        this.routeStopRepository = new RouteStopRepository();
        this.busLocationRepository = new BusLocationRepository();
    }

    public List<String> searchStops(String query) {
        if (query == null || query.trim().isEmpty()) {
            return new ArrayList<>();
        }

        String searchText = query.trim().toLowerCase();

        return stopRepository
                .getAllStops()
                .stream()
                .map(Stop::getStopName)
                .filter(name -> name != null)
                .filter(name -> name.toLowerCase().contains(searchText))
                .distinct()
                .collect(Collectors.toList());
    }

    public List<ETAResponse> searchBus(ETARequest request) {
        if (request == null) {
            throw new IllegalArgumentException("Request cannot be null");
        }

        if (request.getBoardingStop() == null || request.getBoardingStop().trim().isEmpty()) {
            throw new IllegalArgumentException("Boarding stop is required");
        }

        if (request.getDestinationStop() == null || request.getDestinationStop().trim().isEmpty()) {
            throw new IllegalArgumentException("Destination stop is required");
        }

        return calculateETAForAllBuses(request);
    }

    // =========================================================
    // CALCULATE ETA FOR ONE BUS
    // =========================================================

    public ETAResponse calculateETA(ETARequest request) {
        if (request == null) {
            throw new IllegalArgumentException("Request cannot be null");
        }

        Stop boardingStop = findStopByName(request.getBoardingStop());
        Stop destinationStop = findStopByName(request.getDestinationStop());

        if (boardingStop == null || destinationStop == null) {
            throw new IllegalArgumentException("Boarding or Destination stop not found in system.");
        }

        Route route = findMatchingRoute(boardingStop.getStopId(), destinationStop.getStopId());

        if (route == null) {
            throw new IllegalStateException(
                    "No route connects " + request.getBoardingStop() + " to " + request.getDestinationStop()
            );
        }

        List<RouteStop> routeStops = routeStopRepository.getRouteStopsByRouteId(route.getRouteId());
        routeStops.sort(Comparator.comparingInt(RouteStop::getStopOrder));

        RouteStop boardingRouteStop = findRouteStop(routeStops, boardingStop.getStopId());
        RouteStop destinationRouteStop = findRouteStop(routeStops, destinationStop.getStopId());

        if (boardingRouteStop == null || destinationRouteStop == null) {
            throw new IllegalStateException("Boarding or destination stop is not part of the route.");
        }

        List<BusLocation> validBuses = busLocationRepository
                .getAllBusLocations()
                .stream()
                .filter(loc -> loc != null && loc.getRouteId() != null && route.getRouteId().equalsIgnoreCase(loc.getRouteId()))
                .filter(loc -> isBusActive(loc.getStatus()))
                .filter(loc -> !hasBusPassedStop(routeStops, loc, boardingRouteStop.getStopOrder()))
                .collect(Collectors.toList());

        BusLocation selectedBus = validBuses
                .stream()
                .min(Comparator.comparingDouble(bus ->
                        calculateSegmentDistanceToStop(routeStops, bus, boardingRouteStop.getStopOrder())
                ))
                .orElse(null);

        return buildETAResponse(
                request,
                route,
                routeStops,
                boardingRouteStop,
                destinationRouteStop,
                selectedBus
        );
    }

    // =========================================================
    // CALCULATE ETA FOR ALL BUSES
    // =========================================================

    public List<ETAResponse> calculateETAForAllBuses(ETARequest request) {
        List<ETAResponse> responses = new ArrayList<>();

        if (request == null) {
            return responses;
        }

        Stop boardingStop = findStopByName(request.getBoardingStop());
        Stop destinationStop = findStopByName(request.getDestinationStop());

        if (boardingStop == null || destinationStop == null) {
            return responses;
        }

        Route route = findMatchingRoute(boardingStop.getStopId(), destinationStop.getStopId());

        if (route == null) {
            return responses;
        }

        List<RouteStop> routeStops = routeStopRepository.getRouteStopsByRouteId(route.getRouteId());
        routeStops.sort(Comparator.comparingInt(RouteStop::getStopOrder));

        RouteStop boardingRouteStop = findRouteStop(routeStops, boardingStop.getStopId());
        RouteStop destinationRouteStop = findRouteStop(routeStops, destinationStop.getStopId());

        if (boardingRouteStop == null || destinationRouteStop == null) {
            return responses;
        }

        List<BusLocation> validBuses = busLocationRepository
                .getAllBusLocations()
                .stream()
                .filter(loc -> loc != null && loc.getRouteId() != null && route.getRouteId().equalsIgnoreCase(loc.getRouteId()))
                .filter(loc -> isBusActive(loc.getStatus()))
                .filter(loc -> !hasBusPassedStop(routeStops, loc, boardingRouteStop.getStopOrder()))
                .collect(Collectors.toList());

        for (BusLocation bus : validBuses) {
            responses.add(
                    buildETAResponse(
                            request,
                            route,
                            routeStops,
                            boardingRouteStop,
                            destinationRouteStop,
                            bus
                    )
            );
        }

        return responses;
    }

    // =========================================================
    // BUILD ETA RESPONSE
    // =========================================================

    private ETAResponse buildETAResponse(
            ETARequest request,
            Route route,
            List<RouteStop> routeStops,
            RouteStop boardingRouteStop,
            RouteStop destinationRouteStop,
            BusLocation busLocation) {

        ETAResponse response = new ETAResponse();

        String timestamp;
        if (busLocation != null && busLocation.getLastUpdated() != null && !busLocation.getLastUpdated().trim().isEmpty()) {
            timestamp = busLocation.getLastUpdated();
        } else if (request.getTravelTime() != null && !request.getTravelTime().trim().isEmpty()) {
            timestamp = request.getTravelTime();
        } else {
            timestamp = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss"));
        }

        if (busLocation != null) {
            double speed = busLocation.getSpeed();

            response.setBusId(busLocation.getBusId());
            response.setBusNumber(null); // Keep as null to avoid model dependency
            response.setStatus(busLocation.getStatus());

            if ("WAITING".equalsIgnoreCase(busLocation.getStatus()) || "AT_STOP".equalsIgnoreCase(busLocation.getStatus())) {
                response.setStatusBanner("Bus is waiting at " + busLocation.getCurrentStopName());
            } else {
                response.setStatusBanner("Bus is running towards " + busLocation.getNextStopName());
            }

            response.setCurrentStop(busLocation.getCurrentStopName());
            response.setNextStop(busLocation.getNextStopName());
            response.setSpeed(ETACalculator.roundDistance(speed));

            response.setDistanceToNextStop(ETACalculator.roundDistance(busLocation.getDistanceRemaining()));

            double distToBoarding = calculateSegmentDistanceToStop(routeStops, busLocation, boardingRouteStop.getStopOrder());
            double distToDestination = calculateSegmentDistanceToStop(routeStops, busLocation, destinationRouteStop.getStopOrder());

            distToBoarding = ETACalculator.roundDistance(distToBoarding);
            distToDestination = ETACalculator.roundDistance(distToDestination);

            long boardingEtaMins = ETACalculator.calculateETAMinutes(distToBoarding, speed);
            long destinationEtaMins = ETACalculator.calculateETAMinutes(distToDestination, speed);

            response.setBoardingStop(boardingRouteStop.getStopName());
            response.setRemainingDistanceToBoardingStop(distToBoarding);
            response.setBoardingEta(ETACalculator.formatETAString(boardingEtaMins));
            response.setBoardingArrival(ETACalculator.calculateArrivalTime(timestamp, boardingEtaMins));

            response.setDestinationStop(destinationRouteStop.getStopName());
            response.setDestinationRemainingDistance(distToDestination);
            response.setDestinationEta(ETACalculator.formatETAString(destinationEtaMins));
            response.setDestinationArrival(ETACalculator.calculateArrivalTime(timestamp, destinationEtaMins));

            response.setStartingFrom(route.getSource());
            response.setDepartureTime("N/A");
            response.setLatitude(0.0);  // Keep as 0.0 to avoid model dependency
            response.setLongitude(0.0); // Keep as 0.0 to avoid model dependency
            response.setLastUpdated(ETACalculator.format12HourTime(timestamp));

            response.setRouteStops(buildTimeline(routeStops, busLocation, speed));

        } else {
            response.setBusId(null);
            response.setBusNumber(null);
            response.setStatus("NO_BUS");
            response.setStatusBanner("No active bus available on this route");
            response.setSpeed(0.0);
            response.setCurrentStop("N/A");
            response.setNextStop("N/A");
            response.setDistanceToNextStop(0.0);

            response.setBoardingStop(boardingRouteStop.getStopName());
            response.setRemainingDistanceToBoardingStop(0.0);
            response.setBoardingEta("No live bus");
            response.setBoardingArrival("N/A");

            response.setDestinationStop(destinationRouteStop.getStopName());
            response.setDestinationRemainingDistance(0.0);
            response.setDestinationEta("N/A");
            response.setDestinationArrival("N/A");

            response.setStartingFrom(route.getSource());
            response.setDepartureTime("N/A");
            response.setLatitude(0.0);
            response.setLongitude(0.0);
            response.setLastUpdated(ETACalculator.format12HourTime(timestamp));

            response.setRouteStops(buildEmptyTimeline(routeStops));
        }
        if (busLocation != null) {
            etaNotificationService.checkAndSendNotification(response);
        }

        return response;
    }

    // =========================================================
    // CURRENT ROUTE STOP RESOLUTION HELPER
    // =========================================================

    private RouteStop findCurrentRouteStop(
            List<RouteStop> routeStops,
            BusLocation busLocation) {

        if (routeStops == null || busLocation == null) {
            return null;
        }

        // 1. Try currentStopId first
        if (busLocation.getCurrentStopId() != null) {
            RouteStop stopById = findRouteStop(routeStops, busLocation.getCurrentStopId());
            if (stopById != null) {
                return stopById;
            }
        }

        // 2. Fall back to currentStopName match
        if (busLocation.getCurrentStopName() != null) {
            String currentName = busLocation.getCurrentStopName().trim();

            return routeStops.stream()
                    .filter(stop -> stop != null
                            && stop.getStopName() != null
                            && stop.getStopName().trim().equalsIgnoreCase(currentName))
                    .findFirst()
                    .orElse(null);
        }

        return null;
    }

    private double calculateSegmentDistanceToStop(
            List<RouteStop> routeStops,
            BusLocation busLocation,
            int targetStopOrder) {

        if (busLocation == null || routeStops == null) {
            return 0.0;
        }

        RouteStop currentStop = findCurrentRouteStop(routeStops, busLocation);

        if (currentStop == null) {
            return 0.0;
        }

        int currentOrder = currentStop.getStopOrder();

        if (targetStopOrder <= currentOrder) {
            return 0.0;
        }

        double distanceToNextStop = Math.max(0.0, busLocation.getDistanceRemaining());
        int nextStopOrder = currentOrder + 1;

        if (targetStopOrder == nextStopOrder) {
            return distanceToNextStop;
        }

        double totalDistance = distanceToNextStop;

        for (RouteStop routeStop : routeStops) {
            if (routeStop == null) continue;

            int stopOrder = routeStop.getStopOrder();
            if (stopOrder > nextStopOrder && stopOrder <= targetStopOrder) {
                totalDistance += Math.max(0.0, routeStop.getDistanceFromPrevious());
            }
        }

        return totalDistance;
    }

    private boolean hasBusPassedStop(
            List<RouteStop> routeStops,
            BusLocation busLocation,
            int targetStopOrder) {

        if (busLocation == null) {
            return false;
        }

        RouteStop currentStop = findCurrentRouteStop(routeStops, busLocation);

        if (currentStop == null) {
            return false;
        }

        return currentStop.getStopOrder() > targetStopOrder;
    }

    // =========================================================
    // BUILD ROUTE TIMELINE
    // =========================================================

    private List<RouteStopDetailDTO> buildTimeline(
            List<RouteStop> routeStops,
            BusLocation busLocation,
            double speed) {

        List<RouteStopDetailDTO> timeline = new ArrayList<>();

        RouteStop busCurrentStop = findCurrentRouteStop(routeStops, busLocation);
        int currentOrder = busCurrentStop != null ? busCurrentStop.getStopOrder() : 0;

        for (RouteStop routeStop : routeStops) {

            RouteStopDetailDTO item = new RouteStopDetailDTO();

            item.setStopId(routeStop.getStopId());
            item.setStopName(routeStop.getStopName());
            item.setStopOrder(routeStop.getStopOrder());

            int stopOrder = routeStop.getStopOrder();

            boolean isCurrentStop = false;

            if (busCurrentStop != null) {
                if (routeStop.getStopId() != null
                        && busCurrentStop.getStopId() != null
                        && routeStop.getStopId().equalsIgnoreCase(busCurrentStop.getStopId())) {

                    isCurrentStop = true;

                } else if (routeStop.getStopName() != null
                        && busCurrentStop.getStopName() != null
                        && routeStop.getStopName().trim().equalsIgnoreCase(busCurrentStop.getStopName().trim())) {

                    isCurrentStop = true;
                }
            }

            if (isCurrentStop) {
                // 1. Bus is at this stop
                item.setCurrentStop(true);
                item.setExpectedArrivalText("Bus is here");
                item.setDistanceAwayText("");

            } else if (stopOrder < currentOrder) {
                // 2. Bus has passed this stop
                item.setCurrentStop(false);
                item.setExpectedArrivalText("Passed");
                item.setDistanceAwayText("");

            } else {
                // 3. Upcoming stops: Per-segment distance and ETA from previous stop
                item.setCurrentStop(false);

                double segmentDistance;

                if (stopOrder == currentOrder + 1) {
                    segmentDistance = Math.max(0.0, busLocation.getDistanceRemaining());
                } else {
                    segmentDistance = Math.max(0.0, routeStop.getDistanceFromPrevious());
                }

                long segmentEtaMins = ETACalculator.calculateETAMinutes(segmentDistance, speed);

                item.setDistanceAwayText(
                        ETACalculator.roundDistance(segmentDistance) + " km away"
                );

                item.setExpectedArrivalText(
                        ETACalculator.formatETAString(segmentEtaMins)
                );
            }

            timeline.add(item);
        }

        return timeline;
    }

    // =========================================================
    // EMPTY ROUTE TIMELINE
    // =========================================================

    private List<RouteStopDetailDTO> buildEmptyTimeline(List<RouteStop> routeStops) {

        List<RouteStopDetailDTO> timeline = new ArrayList<>();

        for (RouteStop routeStop : routeStops) {
            RouteStopDetailDTO item = new RouteStopDetailDTO();

            item.setStopId(routeStop.getStopId());
            item.setStopName(routeStop.getStopName());
            item.setStopOrder(routeStop.getStopOrder());
            item.setCurrentStop(false);
            item.setExpectedArrivalText("N/A");

            double distFromPrev = Math.max(0.0, routeStop.getDistanceFromPrevious());
            item.setDistanceAwayText(ETACalculator.roundDistance(distFromPrev) + " km away");

            timeline.add(item);
        }

        return timeline;
    }

    private Stop findStopByName(String stopName) {
        if (stopName == null || stopName.trim().isEmpty()) {
            return null;
        }

        return stopRepository
                .getAllStops()
                .stream()
                .filter(stop -> stop != null && stop.getStopName() != null)
                .filter(stop -> stopName.trim().equalsIgnoreCase(stop.getStopName().trim()))
                .findFirst()
                .orElse(null);
    }

    private Route findMatchingRoute(String boardingStopId, String destinationStopId) {
        if (boardingStopId == null || destinationStopId == null) {
            return null;
        }

        for (Route route : routeRepository.getAllRoutes()) {
            if (route == null || route.getRouteId() == null) {
                continue;
            }

            List<RouteStop> stops = routeStopRepository.getRouteStopsByRouteId(route.getRouteId());

            RouteStop boardingStop = findRouteStop(stops, boardingStopId);
            RouteStop destinationStop = findRouteStop(stops, destinationStopId);

            if (boardingStop != null && destinationStop != null && boardingStop.getStopOrder() < destinationStop.getStopOrder()) {
                return route;
            }
        }

        return null;
    }

    private RouteStop findRouteStop(List<RouteStop> stops, String stopId) {
        if (stops == null || stopId == null) {
            return null;
        }

        return stops
                .stream()
                .filter(stop -> stop != null && stop.getStopId() != null)
                .filter(stop -> stopId.equalsIgnoreCase(stop.getStopId()))
                .findFirst()
                .orElse(null);
    }

    private boolean isBusActive(String status) {
        if (status == null) {
            return false;
        }

        String value = status.trim().toUpperCase();

        return "RUNNING".equals(value)
                || "WAITING".equals(value)
                || "AT_STOP".equals(value)
                || "ACTIVE".equals(value);
    }
}