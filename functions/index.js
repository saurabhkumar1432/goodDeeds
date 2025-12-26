const {onDocumentCreated} = require("firebase-functions/v2/firestore");
const {initializeApp} = require("firebase-admin/app");
const {getMessaging} = require("firebase-admin/messaging");
const {getFirestore} = require("firebase-admin/firestore");
const {logger} = require("firebase-functions");

initializeApp();

/**
 * Sends a push notification when a new notification is created in Firestore
 */
exports.sendNotificationOnCreate = onDocumentCreated(
    "notifications/{notificationId}",
    async (event) => {
      try {
        const notification = event.data.data();
        logger.info("New notification created:", notification);

        // Get receiver's FCM token
        const receiverDoc = await getFirestore()
            .collection("users")
            .doc(notification.receiverId)
            .get();

        if (!receiverDoc.exists) {
          logger.warn("Receiver not found:", notification.receiverId);
          return;
        }

        const fcmToken = receiverDoc.data().fcmToken;
        if (!fcmToken) {
          logger.warn("No FCM token for user:", notification.receiverId);
          return;
        }

        // Create FCM message
        const message = {
          token: fcmToken,
          notification: {
            title: notification.title,
            body: notification.message,
          },
          data: {
            type: notification.type,
            notificationId: event.params.notificationId,
            senderId: notification.senderId,
            senderName: notification.senderName,
            points: notification.points?.toString() || "0",
            transactionMessage: notification.transactionMessage || "",
          },
          android: {
            priority: "high",
            notification: {
              sound: "default",
              channelId: "brownie_points",
            },
          },
        };

        // Send the notification
        const response = await getMessaging().send(message);
        logger.info("Notification sent successfully:", response);
      } catch (error) {
        logger.error("Error sending notification:", error);
      }
    },
);


const {setGlobalOptions} = require("firebase-functions");
const {onRequest} = require("firebase-functions/https");
const logger = require("firebase-functions/logger");

// For cost control, you can set the maximum number of containers that can be
// running at the same time. This helps mitigate the impact of unexpected
// traffic spikes by instead downgrading performance. This limit is a
// per-function limit. You can override the limit for each function using the
// `maxInstances` option in the function's options, e.g.
// `onRequest({ maxInstances: 5 }, (req, res) => { ... })`.
// NOTE: setGlobalOptions does not apply to functions using the v1 API. V1
// functions should each use functions.runWith({ maxInstances: 10 }) instead.
// In the v1 API, each function can only serve one request per container, so
// this will be the maximum concurrent request count.
setGlobalOptions({ maxInstances: 10 });

// Create and deploy your first functions
// https://firebase.google.com/docs/functions/get-started

// exports.helloWorld = onRequest((request, response) => {
//   logger.info("Hello logs!", {structuredData: true});
//   response.send("Hello from Firebase!");
// });
