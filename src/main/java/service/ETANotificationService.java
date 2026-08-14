 package service;
 
import dto.ETAResponse;
 
import java.util.HashMap;

import java.util.Map;
 
public class ETANotificationService {
 
    private final BusNotificationService busNotificationService =

            new BusNotificationService();
 
    /*

     * Stores the last notification minute sent for each bus.

     *

     * Example:

     * BUS107 -> 80

     *

     * This prevents the same notification from being

     * sent repeatedly while the ETA is being checked.

     */

    private final Map<String, Integer> lastNotificationSent =

            new HashMap<>();
 
    // =========================================================

    // CHECK ETA AND SEND NOTIFICATION

    // =========================================================
 
    public synchronized void checkAndSendNotification(

            ETAResponse response)
    
    {
    	 System.out.println("[ETA-NOTIFICATION] checkAndSendNotification() called");
    	 
        if (response == null) {

            return;

        }
 
        String busId = response.getBusId();
 
        if (busId == null || busId.trim().isEmpty()) {

            return;

        }
 
        String boardingEta = response.getBoardingEta();
 
        if (boardingEta == null || boardingEta.trim().isEmpty()) {

            return;

        }
 

        int etaMinutes = extractMinutes(boardingEta);
        System.out.println("[ETA-NOTIFICATION] Boarding ETA = " + boardingEta);

        System.out.println("[ETA-NOTIFICATION] ETA minutes = " + etaMinutes);
         
 
        if (etaMinutes < 0) {

            return;

        }
 
      

        if (!shouldNotify(etaMinutes)) {

            return;

        }
 
        sendOnce(

                busId,

                etaMinutes,

                "Bus arriving in " + etaMinutes + " minutes",

                buildMessage(response, etaMinutes)

        );

    }
 
    private boolean shouldNotify(int etaMinutes) {
 
        if (etaMinutes <= 0) {

            return false;

        }
 
         

        if (etaMinutes >= 20 && etaMinutes <= 100) {

            return etaMinutes % 20 == 0;

        }
 
        /*

         * Final 10 minutes:

         *

         * 10

         * 9

         * 8

         * 7

         * 6

         * 5

         * 4

         * 3

         * 2

         * 1

         */

        if (etaMinutes >= 1 && etaMinutes <= 10) {

            return true;

        }
 
        return false;

    }
 
    // =========================================================

    // BUILD NOTIFICATION MESSAGE

    // =========================================================
 
    private String buildMessage(

            ETAResponse response,

            int etaMinutes) {
 
        String boardingStop =

                response.getBoardingStop();
 
        if (boardingStop == null ||

                boardingStop.trim().isEmpty()) {
 
            boardingStop = "your boarding stop";

        }
 
        if (etaMinutes == 1) {
 
            return "Your bus "

                    + response.getBusId()

                    + " is almost at "

                    + boardingStop

                    + ". It will arrive in about 1 minute.";

        }
 
        return "Your bus "

                + response.getBusId()

                + " will reach "

                + boardingStop

                + " in about "

                + etaMinutes

                + " minutes.";

    }
 
    // =========================================================

    // SEND ONLY ONCE FOR EACH ETA MINUTE

    // =========================================================
 
    private void sendOnce(

            String busId,

            int notificationMinute,

            String title,

            String body) {
 
        Integer previousMinute =

                lastNotificationSent.get(busId);
 
        /*

         * Prevent duplicate notifications.

         *

         * Example:

         *

         * ETA = 80

         * -> send notification

         *

         * ETA still = 80

         * -> don't send again

         */

        if (previousMinute != null &&

                previousMinute == notificationMinute) {
 
            return;

        }
 
        /*

         * Store the notification that was sent.

         */

        lastNotificationSent.put(

                busId,

                notificationMinute

        );
 
        System.out.println(

                "================================="

        );
 
        System.out.println(

                "Sending ETA notification"

        );
 
        System.out.println(

                "Bus ID : " + busId

        );
 
        System.out.println(

                "ETA    : " + notificationMinute

                        + " minutes"

        );
 
        System.out.println(

                "Title  : " + title

        );
 
        System.out.println(

                "Body   : " + body

        );
 
        System.out.println(

                "================================="

        );
 
        /*

         * Send notification to all active passengers

         * subscribed to this bus.

         */

        busNotificationService.notifyBusPassengers(

                busId,

                title,

                body

        );

    }
 
    // =========================================================

    // CONVERT ETA STRING TO MINUTES

    // =========================================================
 
    private int extractMinutes(String eta) {
 
        try {
 
            String value =

                    eta.trim().toLowerCase();
 
            /*

             * Example:

             * "Arrived"

             */

            if (value.equals("arrived")) {

                return 0;

            }
 
            int totalMinutes = 0;
 
            /*

             * Handle:

             *

             * "1 hr"

             * "1 hr 20 mins"

             * "2 hrs 10 mins"

             */

            if (value.contains("hr")) {
 
                String hoursPart =

                        value.substring(

                                0,

                                value.indexOf("hr")

                        ).trim();
 
                hoursPart =

                        hoursPart.replaceAll(

                                "[^0-9]",

                                ""

                        );
 
                if (!hoursPart.isEmpty()) {
 
                    totalMinutes +=

                            Integer.parseInt(hoursPart) * 60;

                }
 
                /*

                 * Extract minutes after "hr".

                 */

                if (value.contains("mins")) {
 
                    String minutesPart =

                            value.substring(

                                    value.indexOf("hr") + 2

                            );
 
                    minutesPart =

                            minutesPart.replaceAll(

                                    "[^0-9]",

                                    ""

                            );
 
                    if (!minutesPart.isEmpty()) {
 
                        totalMinutes +=

                                Integer.parseInt(minutesPart);

                    }

                }
 
                return totalMinutes;

            }
 
            /*

             * Handle:

             *

             * "100 mins"

             * "80 mins"

             * "20 mins"

             * "10 mins"

             * "1 min"

             */

            String number =

                    value.replaceAll(

                            "[^0-9]",

                            ""

                    );
 
            if (number.isEmpty()) {

                return -1;

            }
 
            return Integer.parseInt(number);
 
        } catch (Exception e) {
 
            System.err.println(

                    "Could not parse ETA: " + eta

            );
 
            return -1;

        }

    }

}
 