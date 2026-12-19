const admin = require("firebase-admin");
const path = require("path");

const serviceAccountPath = process.env.SERVICE_ACCOUNT;
if (!serviceAccountPath) {
  console.error("SERVICE_ACCOUNT path is required");
  process.exit(1);
}

const serviceAccount = require(path.resolve(serviceAccountPath));
admin.initializeApp({
  credential: admin.credential.cert(serviceAccount)
});

async function main() {
  const tag = process.env.RELEASE_TAG || "";
  const version = process.env.APP_VERSION || tag.replace(/^v/i, "") || "baru";
  const label = tag || ("v" + version);
  const title = `LIGHT-Zenith ${label} tersedia`;
  const body = "Update baru sudah rilis. Buka aplikasi untuk memeriksa dan mengunduh pembaruan.";
  const message = {
    topic: "updates",
    notification: { title, body },
    data: {
      type: "update",
      version: String(version),
      tag: String(tag),
      title,
      body
    },
    android: {
      priority: "high",
      notification: {
        channelId: "zenith_updates",
        color: "#A855F7",
        sound: "default"
      }
    }
  };
  const id = await admin.messaging().send(message);
  console.log("FCM update notification sent to topic 'updates':", id);
}

main().catch((err) => {
  console.error("Failed to send FCM notification:", err);
  process.exit(1);
});
