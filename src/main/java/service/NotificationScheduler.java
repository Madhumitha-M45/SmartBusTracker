package service;
 
import java.util.List;

import java.util.concurrent.Executors;

import java.util.concurrent.ScheduledExecutorService;

import java.util.concurrent.TimeUnit;
 
import dto.ETARequest;

import dto.ETAResponse;

import model.DeviceToken;

import repository.DeviceTokenRepository;
 
public class NotificationScheduler {
 
    private final ScheduledExecutorService scheduler =

            Executors.newSingleThreadScheduledExecutor();
 
    private final DeviceTokenRepository deviceTokenRepository =

            new DeviceTokenRepository();
 
    private final ETAService etaService =

            new ETAService();
 
    private final ETANotificationService etaNotificationService =

            new ETANotificationService();
 
    public void start() {
 
        System.out.println(

                "[NOTIFICATION] Notification scheduler starting..."

        );

        scheduler.scheduleAtFixedRate(

                this::checkNotifications,

                10,

                30,

                TimeUnit.SECONDS

        );
 
        System.out.println(

                "[NOTIFICATION] Notification scheduler started"

        );

    }
 
    private void checkNotifications() {
 
        try {
 
            System.out.println(

                    "[NOTIFICATION] Checking active subscriptions..."

            );
 
            /*

             * We need all active passenger subscriptions.

             *

             * This method should return all active device tokens.

             */

            List<DeviceToken> subscriptions =

                    deviceTokenRepository.findAllActive();
 
            if (subscriptions == null || subscriptions.isEmpty()) {
 
                System.out.println(

                        "[NOTIFICATION] No active subscriptions"

                );
 
                return;

            }
 
            System.out.println(

                    "[NOTIFICATION] Active subscriptions: "

                            + subscriptions.size()

            );
 
            for (DeviceToken subscription : subscriptions) {
 
                processSubscription(subscription);
 
            }
 
        } catch (Exception e) {
 
            System.err.println(

                    "[NOTIFICATION] Scheduler error"

            );
 
            e.printStackTrace();

        }

    }
 
    private void processSubscription(

            DeviceToken subscription) {
 
        if (subscription == null) {

            return;

        }
 
        if (!subscription.isActive()) {

            return;

        }
 
        if (subscription.isCompleted()) {

            return;

        }
 
        String busId =

                subscription.getBusId();
 
        String boardingStop =

                subscription.getBoardingStop();
 
        String destinationStop =

                subscription.getDestinationStop();
 
        if (busId == null ||

                busId.trim().isEmpty()) {
 
            return;

        }
 
        if (boardingStop == null ||

                boardingStop.trim().isEmpty()) {
 
            return;

        }
 
        if (destinationStop == null ||

                destinationStop.trim().isEmpty()) {
 
            return;

        }
 
        try {
 
            ETARequest request =

                    new ETARequest();
 
            request.setBoardingStop(

                    boardingStop

            );
 
            request.setDestinationStop(

                    destinationStop

            );
 
            request.setTravelTime("N/A");
 
          

            List<ETAResponse> responses =

                    etaService.calculateETAForAllBuses(

                            request

                    );
 
            if (responses == null ||

                    responses.isEmpty()) {
 
                System.out.println(

                        "[NOTIFICATION] No active bus for "

                                + boardingStop

                                + " -> "

                                + destinationStop

                );
 
                return;

            }
            for (ETAResponse response : responses) {
 
                if (response == null) {

                    continue;

                }
 
                if (response.getBusId() == null) {

                    continue;

                }
 
                if (!response.getBusId()

                        .equalsIgnoreCase(busId)) {
 
                    continue;

                }
 
                System.out.println(

                        "[NOTIFICATION] "

                                + busId

                                + " ETA to "

                                + boardingStop

                                + " = "

                                + response.getBoardingEta()

                );
 
                /*

                 * Send only if the ETA matches

                 * one of our notification points.

                 */

                etaNotificationService

                        .checkAndSendNotification(

                                response

                        );
 
                break;

            }
 
        } catch (Exception e) {
 
            System.err.println(

                    "[NOTIFICATION] Failed for bus "

                            + busId

            );
 
            e.printStackTrace();

        }

    }
 
    public void stop() {
 
        System.out.println(

                "[NOTIFICATION] Stopping notification scheduler..."

        );
 
        scheduler.shutdownNow();
 
        System.out.println(

                "[NOTIFICATION] Notification scheduler stopped"

        );

    }

}
 