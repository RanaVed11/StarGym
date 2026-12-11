# Database design (ER diagram)

```mermaid
erDiagram
    USERS ||--o| MEMBERS : "member login (user_id)"
    MEMBERS ||--o{ MEMBERSHIPS : has
    MEMBERSHIP_PLANS ||--o{ MEMBERSHIPS : "price copied at purchase"
    MEMBERSHIPS ||--o{ PAYMENTS : "paid by"
    MEMBERS ||--o{ PAYMENTS : makes
    MEMBERS ||--o{ ATTENDANCE : "checks in"
    TRAINERS ||--o{ MEMBERS : "assigned to (trainer_id)"
    MEMBERSHIPS ||--o{ PAYMENT_ORDERS : "gateway order"
    PAYMENT_ORDERS ||--o{ PAYMENT_WEBHOOK_EVENTS : "events (by event_id)"
    MEMBERS ||--o{ NOTIFICATIONS : "member_id (null = owner/staff)"
    EMAIL_OUTBOX }o--o| PAYMENTS : "receipt attachment"
    USERS { bigint id PK  varchar username UK "= email"  varchar email UK  enum role "OWNER STAFF MEMBER"  boolean active }
    MEMBERS { bigint id PK  varchar member_code UK "GYM-10001"  varchar phone UK  varchar email  bigint user_id  boolean personal_trainer_required  bigint trainer_id }
    MEMBERSHIP_PLANS { bigint id PK  varchar name  int duration_value  enum duration_unit  decimal price  decimal discount  boolean active }
    MEMBERSHIPS { bigint id PK  bigint member_id FK  bigint plan_id FK  date start_date  date end_date  decimal final_amount  decimal paid_amount  decimal pending_amount  enum status }
    PAYMENTS { bigint id PK  bigint membership_id FK  decimal amount  enum method  enum type "PAYMENT REFUND"  enum verification_mode "CASH_CONFIRMED MANUAL AUTOMATIC"  varchar receipt_no UK  varchar idempotency_key UK  varchar gateway_order_id  varchar gateway_payment_id }
    PAYMENT_ORDERS { bigint id PK  varchar gateway_order_id UK  bigint membership_id  decimal amount  varchar status }
    PAYMENT_WEBHOOK_EVENTS { bigint id PK  varchar event_id UK  varchar result }
    OTP_TOKENS { bigint id PK  varchar email  varchar code_hash  datetime expires_at  int attempts  boolean used }
    PENDING_REGISTRATIONS { bigint id PK  varchar email  varchar code_hash  datetime expires_at }
    EMAIL_OUTBOX { bigint id PK  varchar to_email  varchar status  int attempts  varchar dedupe_key UK }
    NOTIFICATIONS { bigint id PK  bigint member_id  boolean seen  varchar dedupe_key UK }
    TRAINERS { bigint id PK  varchar full_name  boolean available  boolean active }
    ATTENDANCE { bigint id PK  bigint member_id FK  date attendance_date  datetime check_in_at  datetime check_out_at }
    EXPENSES { bigint id PK  enum category  decimal amount  date expense_date }
    AUDIT_LOGS { bigint id PK  varchar username  varchar role  varchar action  varchar entity }
    GYM_SETTINGS { bigint id PK  varchar gym_name  varchar upi_qr_file  varchar contact_phone  boolean staff_can_assign_trainer }
```

## Why it is normalized
* Each fact lives in one place: plan price in `membership_plans`, but the price a member actually agreed to is **copied** into `memberships` (history never changes when a plan is edited).
* `payments` is an append-only ledger. Refunds are new rows (`type=REFUND`), never edits.
* Notifications, emails, webhook events and OTPs have their own tables so delivery status, retries and idempotency are explicit.
* UNIQUE keys prevent duplicates: member phone, member code, receipt number, idempotency key, webhook event id, notification dedupe key, email dedupe key.
