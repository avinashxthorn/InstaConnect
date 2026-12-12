# InstaConnect

Native Java Android companion for the owner's private InstaConnect Site and MCP tools. Android 9+ (API 28), target 35. No WebView, Instagram credentials, cookies, accessibility automation or external app dependencies.

## Pairing and operation

1. Install a verified APK, open the private Site from Home and sign in as its owner.
2. Create a pairing code. Paste it into the app within five minutes. Do not send it to anyone. It includes a single-use nonce and a longer-lived Site gateway credential. Clear clipboard history. Device secrets use Android Keystore AES-GCM and backups are disabled.
3. Grant notification listener access only if comfortable with the broad OS permission. Only new Instagram message notifications are processed. Previews from multiple signed-in accounts may appear.
4. Check Home for a recent sync. Inbox shows up to 60 previews for up to 24 hours. Tap Reply to queue an explicit response, or use the MCP tools in ChatGPT. An active matching Instagram notification and compatible RemoteInput action are required. Polling runs about every 20 seconds while the OS keeps the listener connected.
5. In People, approve recognized private conversations. A stable shortcut or sender key is required. Approval is scoped to notification metadata, not a verified Instagram account. Group markers and missing IDs block approval. In Rules, save case-insensitive exact matches, then enable. Default is off. Saving rules or removing approval switches automation off. One automatic reply per minute across the device.
6. Emergency stop immediately blocks new capture and sends locally, then requests cancellation on the server. If offline, reopen the app when online to sync the stop. Resume discards pending commands with automation off. Already submitted actions cannot be recalled. Revoke notification access and use Disconnect & clear on the Site before forgetting the phone.

## Architecture

The phone uses the same private backend as the MCP server via POST /v1/pair, /v1/sync, /v1/manage and /v1/ack. The public project contains only the Site origin. The service checks the device token and matches commands to unique notification IDs. The app rechecks authorization and active notification identity before submitting an action. It never retries an uncertain send. Submitted to Android means the PendingIntent was invoked. Delivery cannot be confirmed. Check Logs for unsupported, failed, expired and unknown results. OS suspension, revoked access, hidden previews, a changed message or dismissed notification can prevent replies. Incoming previews are buffered in memory until synced and may be lost on process death.

## Build and test

Use JDK 17, Gradle 8.10.2 and Android SDK 35. Run the same commands as .github/workflows/android.yml, or open the project with Android Studio and choose local Gradle 8.10.2. The primary build is gradle :app:assembleDebug. GitHub Actions runs standalone policy checks and compiles, verifies and uploads a non-debuggable test APK. Each clean CI runner can use a different debug signing certificate. Uninstall a differently signed build before switching and pair again. No signing secrets are committed.

## Device verification

Use a consenting test contact. Check that an incoming notification appears once, dismissed actions cannot send, a manual reply only submits to Android, and a nonapproved sender cannot trigger automation. Verify stop offline and after restart. Policy tests do not exercise Instagram, the Android OS or live delivery.

The workflow also installs the signed build on an Android 15 emulator and checks that the unpaired screen launches. No pairing secrets or live Instagram data are used.
