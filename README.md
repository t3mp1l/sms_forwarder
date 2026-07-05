# SMS & Notification Forwarder

Android app that catches incoming SMS and app notifications and POSTs them to a webhook as JSON.

Only run it on a device you own and with the owner's consent — you're piping potentially sensitive messages to a server, so point it at an endpoint you control.

## What it can do

- Catches incoming SMS through a `BroadcastReceiver`, multipart messages included.
- Catches notifications from any app via a `NotificationListenerService`.
- Writes every event to a local Room DB before sending, and retries failures through WorkManager, so nothing is lost on a flaky connection.
- Runs as a foreground service and comes back after a reboot.
- Webhook URL is whatever you configure.

## Payload

```json
{
  "event_id":      "uuid — idempotency key",
  "event_type":    "sms | notification",
  "source":        "+19001234567 | com.telegram.app",
  "title":         null,
  "body":          "message text",
  "timestamp_ms":  1710000000000,
  "timestamp_iso": "2024-03-10T00:00:00Z",
  "device_id":     "my-phone",
  "app_version":   "1.0.0"
}
```

## Setup

Open **Settings** from the menu, set the webhook URL and a device identifier, then toggle **Forward SMS** and/or **Forward Notifications**. For notifications you also have to tap **Grant Access** and allow it in the system settings screen.

## Permissions

| Permission | Type | Why |
|------------|------|-----|
| `RECEIVE_SMS` | runtime | receive SMS |
| `POST_NOTIFICATIONS` | runtime (API 33+) | show the service notification |
| `INTERNET` | normal | POST to the webhook |
| `FOREGROUND_SERVICE` | normal | background service |
| `RECEIVE_BOOT_COMPLETED` | normal | auto-start after reboot |
| Notification Listener | special | granted by hand in system settings |

## How it flows

```
SmsReceiver / AppNotificationListenerService
        |
        v
ForwardRepository  -->  Room DB (event queue)
        |
        v
ForwarderForegroundService  -->  WebhookClient  -->  HTTP POST
        |                              |
        |                    5xx / network error
        v                              |
  markRetrying()              RetryWorker (WorkManager)
```

## Build

```bash
./gradlew assembleDebug
```

Minimum Android 8.0 (API 26).

## License

MIT.
