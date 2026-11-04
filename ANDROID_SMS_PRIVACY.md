# FinPilot Android SMS Privacy Documentation

## Overview

FinPilot's Android companion application includes an optional Automatic Transaction Detection feature that reads incoming SMS messages to detect financial transactions from banks and UPI services.

This document describes how the feature works, what data is processed, what data is stored, and how users can control it.

---

## Why SMS Access Is Required

FinPilot cannot detect bank and UPI transaction notifications without access to incoming SMS messages.

Indian banks and UPI services (HDFC, ICICI, SBI, Axis, PayTm, PhonePe, GPay, etc.) send financial transaction confirmations via SMS in real time.

To automatically detect these and create transaction records in the user's FinPilot account, the app must receive and process these incoming SMS messages.

**The permission used:** `android.permission.RECEIVE_SMS`

**Optional scan permission (not currently used):** `android.permission.READ_SMS`

---

## What Data Is Processed

The app processes **only the following** for each incoming SMS:

1. **Sender ID** — to determine if the message appears to come from a bank or financial service
2. **Message body** — parsed locally to extract transaction details

**The message body is processed on-device and immediately discarded.** It is never stored in any database and never transmitted to any server.

---

## What Is Ignored

The following SMS categories are **silently ignored** and never processed:

| Category | Examples |
|---|---|
| OTP / Verification | "Your OTP is 348921", "verification code" |
| Personal messages | Any message not matching financial patterns |
| Promotional / Marketing | "% off", "offer valid", "apply now", "loan offer" |
| Non-financial sender | Messages from unknown or non-financial senders |
| Low-confidence messages | Messages that don't meet the confidence threshold |

---

## What Is Extracted (Structured Data Only)

When a financial transaction SMS is detected, only the following structured data is extracted:

```json
{
  "type": "expense",
  "title": "Amazon",
  "amount": 850.00,
  "category": "Shopping",
  "date": "2026-08-23",
  "source": "sms",
  "sourceReference": "UPI123456789"
}
```

**The raw SMS body is never stored or transmitted.**

---

## What Is Uploaded to the Server

Only the structured transaction data listed above is sent to the FinPilot backend via HTTPS.

The following is **never** uploaded:
- Raw SMS messages
- OTP values
- Bank account numbers (only last 4 digits may be used in deduplication if present in the reference)
- UPI PINs
- CVV or card numbers
- Personal conversation content
- SMS inbox history

---

## Local Storage

The Android app stores the following locally using the Room database:

| Field | Purpose |
|---|---|
| `type` | income / expense |
| `title` | Merchant name |
| `amount` | Transaction amount |
| `category` | Auto-classified category |
| `date` | Transaction date |
| `sourceReference` | Deduplication fingerprint |
| `status` | PENDING / SYNCED / FAILED |

**Raw SMS body is never stored in the local database.**

---

## User Consent and Control

- **The feature is disabled by default.** Users must explicitly enable it in Settings.
- **The user can disable detection at any time** using the toggle in Settings.
- **In Confirm Mode (default):** Each detected transaction is shown to the user for review before it is added.
- **In Auto-Add Mode (optional):** High-confidence transactions are added automatically. Users must explicitly enable this.
- **The user can ignore any detected transaction** — it will not be added.
- **Logout automatically disables detection.**

---

## Data Sharing

FinPilot does **not**:
- Sell SMS data to any third party
- Share SMS data with advertising networks
- Send SMS data to any AI/ML service
- Upload the user's SMS inbox
- Use SMS data for any purpose other than financial transaction tracking within the user's own FinPilot account

---

## Permissions Declared

| Permission | Reason |
|---|---|
| `RECEIVE_SMS` | Detect incoming financial transaction SMS in real time |
| `INTERNET` | Upload structured transaction data to FinPilot backend |
| `ACCESS_NETWORK_STATE` | Determine connectivity before sync attempts |
| `POST_NOTIFICATIONS` | Show transaction-detected notifications (Android 13+) |
| `RECEIVE_BOOT_COMPLETED` | Re-enable sync after device reboot |
| `FOREGROUND_SERVICE` | Background sync service |

---

## Google Play Policy Considerations

### SMS Permission Policy

Google Play restricts use of `READ_SMS` and `RECEIVE_SMS` permissions. FinPilot's use case may qualify under the **"SMS-based money management"** permitted use case, subject to Play Console declaration and Google review.

**Requirements for Play Store submission include:**

1. **Permissions Declaration Form:** Declare the specific use case (SMS-based money management) in the Play Console
2. **Privacy Policy:** A published privacy policy explaining SMS data usage
3. **Core Functionality:** SMS access must be core to the app's functionality (which it is for this feature)
4. **No Advertising Use:** SMS data must not be used for advertising (FinPilot does not use it for advertising)
5. **Minimum Necessary Data:** Only financial transaction data is processed (compliant)
6. **User Consent:** Explicit opt-in required (compliant — disabled by default)

### Important Notes

- **Play Store approval is not guaranteed.** Google reviews SMS permission declarations individually.
- The app should be submitted with the `READ_SMS` permission only if an inbox-scan feature is implemented and deemed necessary. Currently only `RECEIVE_SMS` is required for real-time detection.
- Follow the latest [Play Console SMS permission declaration guidelines](https://support.google.com/googleplay/android-developer/answer/9214102) when submitting.

---

## Security Notes

- JWT authentication token is stored using `EncryptedSharedPreferences` (Android Keystore backed)
- Passwords are **never stored** — only the JWT token
- User identity is always derived from the verified JWT token on the server — the Android app never sends a user ID
- API communication uses HTTPS in production
- Logging is disabled in release builds — tokens and SMS content are never logged

---

## How to Disable

Users can disable Automatic Transaction Detection at any time:

1. Open FinPilot Android → Settings
2. Toggle **Automatic Transaction Detection** to OFF
3. SMS detection stops immediately

Alternatively, logging out of the Android app automatically disables detection.

---

*This document should be linked from the Play Console SMS permissions declaration and the app's privacy policy.*
