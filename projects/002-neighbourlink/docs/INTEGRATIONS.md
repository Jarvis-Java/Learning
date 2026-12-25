# Integration plan

| Capability | Candidate | State | Production controls |
|---|---|---|---|
| Maps | OSM/MapLibre or commercial map | Design | provider policy, API key restrictions, geocoding quotas |
| Payments | Razorpay/Stripe/other supported India provider | Sandbox boundary | signed webhooks, idempotency, refund/reconciliation |
| Email | SES/SendGrid/SMTP | Contract only | bounce/complaint handling, SPF/DKIM/DMARC |
| SMS/WhatsApp | Approved local provider | Contract only | consent, template approval, delivery receipts |
| Video | Jitsi/WebRTC | Design only | authenticated short-lived room tokens, TURN, retention |
| Chat | WebSocket + durable message store | Design only | moderation, encryption, abuse reporting |
| Storage | GCS/S3/MinIO | Local MinIO | signed URLs, malware scan, lifecycle |
| Events | Kafka/PubSub | Local Kafka | schema registry, outbox/inbox, DLQ and replay |

All provider credentials are externalised. Mock/sandbox mode must be clearly labelled and must never be presented as a real payment or delivery.
