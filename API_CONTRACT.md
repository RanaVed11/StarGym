# StarGym API contract (source of truth for backend + frontend)
Base: `/api`. JSON. Dates ISO (`2026-11-30`), datetimes ISO local (`2026-11-30T10:15:00`). Money = numbers (INR).
Auth: `Authorization: Bearer <jwt>` on everything except POST /api/auth/login.
Roles: OWNER, STAFF. Errors: HTTP status + `{status,error,message,fieldErrors:{field:msg},timestamp}`. 401 bad/missing/expired token, 403 wrong role.
Page: `{content:[],page,size,totalElements,totalPages}` ; query `page` (0-based), `size`.

AUTH
- POST /auth/login {username,password} -> {token,username,fullName,role}
- GET /auth/me -> {id,username,fullName,role}

DASHBOARD
- GET /dashboard/owner (OWNER) -> {totalMembers,activeMembers,inactiveMembers,expiredMemberships,todaysAttendance,monthlyRevenue,totalRevenue,pendingPayments,expiringSoon,totalStaff,newRegistrations}
- GET /dashboard/staff -> {todaysCheckIns,activeMembers,newMembersToday,expiringSoon,pendingPayments,currentOccupancy}

MEMBERS (OWNER+STAFF unless noted)
- GET /members?q=&status=&page=&size= -> Page<Member>   (q matches name/phone/memberCode)
- POST /members {fullName,phone,email?,dateOfBirth?,gender?,address?,emergencyContact?,notes?} -> Member (409 duplicate phone)
- GET /members/{id} -> Member ; PUT /members/{id} (same body)
- PATCH /members/{id}/status {status} (OWNER) status: ACTIVE|INACTIVE|SUSPENDED
- GET /members/{id}/memberships -> [Membership]
Member = {id,memberCode("GYM-10001"),fullName,phone,email,dateOfBirth,gender,address,emergencyContact,status,notes,registeredAt,currentMembershipStatus,currentMembershipEnd}

PLANS
- GET /membership-plans?activeOnly=true -> [Plan]  (both roles)
- POST /membership-plans (OWNER) {name,durationValue,durationUnit(DAYS|MONTHS),price,discount?,benefits?,description?} -> Plan
- PUT /membership-plans/{id} (OWNER) ; PATCH /membership-plans/{id}/status (OWNER) {active}
Plan = {id,name,durationValue,durationUnit,price,discount,benefits,description,active}

MEMBERSHIPS (both roles)
- POST /memberships {memberId,planId,startDate?,discount?} -> Membership
- POST /memberships/{id}/renew {planId?} -> Membership (new one starting after current end, or today if expired)
- GET /memberships?memberId=&status=&page=&size= -> Page<Membership>
- GET /memberships/expiring?days=7 -> [Membership]
- GET /memberships/pending -> [Membership] (pendingAmount>0)
- PATCH /memberships/{id}/status (OWNER) {status} (CANCELLED|SUSPENDED)
Membership = {id,memberId,memberCode,memberName,planId,planName,startDate,endDate,originalPrice,discount,finalAmount,paidAmount,pendingAmount,status(PENDING_PAYMENT|ACTIVE|EXPIRED|SUSPENDED|CANCELLED),createdAt}

PAYMENTS
- POST /payments {membershipId,amount,method(CASH|UPI|CARD|OTHER),transactionReference?,notes?,idempotencyKey?} -> Payment (400 if amount<=0 or > pending; UPI requires transactionReference)
- GET /payments?memberId=&membershipId=&page=&size= -> Page<Payment>
- GET /payments/{id} -> Payment
- POST /payments/{id}/refund (OWNER) {amount,reason} -> Payment(type REFUND)
Payment = {id,receiptNo,membershipId,memberId,memberName,amount,method,transactionReference,paidAt,type(PAYMENT|REFUND),collectedBy,notes}

SETTINGS
- GET /settings (both) -> {gymName,hasUpiQr,upiId,reminderDays}
- PUT /settings (OWNER) {gymName,upiId?}
- POST /settings/upi-qr (OWNER) multipart field `file` (png/jpg, <=2MB)
- GET /settings/upi-qr (both) -> image bytes (needs auth header; fetch as blob)

ATTENDANCE (both roles)
- POST /attendance/check-in {memberCode} -> Attendance  (400 with useful message e.g. "Membership expired on 25 November 2026. Renew membership before checking in.")
- POST /attendance/check-out {memberCode} -> Attendance
- GET /attendance/today -> [Attendance] ; GET /attendance/inside -> [Attendance]
- GET /attendance/member/{memberId} -> [Attendance]
Attendance = {id,memberId,memberCode,memberName,date,checkInAt,checkOutAt,recordedBy}

NOTIFICATIONS (both)
- GET /notifications?unreadOnly=false&page=&size= -> Page<Notification>
- GET /notifications/unread-count -> {count}
- PATCH /notifications/{id}/read ; POST /notifications/read-all
Notification = {id,type,title,message,read,createdAt}

STAFF (OWNER)
- GET /staff -> [Staff]; POST /staff {username,password,fullName,phone?,email?,position?,joiningDate?,salary?}; PUT /staff/{id} (no password); PATCH /staff/{id}/status {active}
Staff = {id,username,fullName,phone,email,position,joiningDate,salary,active}

EXPENSES (OWNER)
- GET /expenses?page=&size= -> Page<Expense>; POST /expenses {category,amount,expenseDate,description?}; DELETE /expenses/{id}
Expense = {id,category,amount,expenseDate,description}  category: RENT|ELECTRICITY|SALARY|EQUIPMENT|MAINTENANCE|MARKETING|OTHER

REPORTS (OWNER)
- GET /reports/monthly-revenue?months=6 -> [{month:"2026-11",revenue}]
- GET /reports/summary?from=&to= -> {revenue,expenses,netProfit}
- GET /reports/payment-methods -> [{method,total}]
- GET /reports/plan-distribution -> [{plan,count}]
- GET /reports/export/payments.csv?from=&to= -> text/csv (fetch as blob)

AUDIT (OWNER): GET /audit-logs?page=&size= -> Page<{id,username,role,action,entity,entityId,details,createdAt}>

Seed users (dev): owner / Owner@123 (OWNER), staff / Staff@123 (STAFF).

---
# StarGym v2 additions (passwordless auth, members, trainers, receipts, webhook)

Auth has changed: there is **no password login**. `POST /api/auth/login` was removed.

| Method | Endpoint | Role | Body / notes |
|---|---|---|---|
| POST | /api/auth/otp/request | public | `{email}` -> `{message, devOtp}`; same answer whether or not the email exists; max 3 codes / 10 min |
| POST | /api/auth/otp/verify | public | `{email, code}` -> `{token, tokenType, expiresInSeconds, username, fullName, role}`; 5 tries, 5 min |
| GET | /api/auth/me | any | current user |
| GET | /api/public/gym | public | name, phone, email, address |
| GET | /api/public/plans | public | active plans |
| POST | /api/public/register/start | public | `{fullName, email, phone, dateOfBirth?, gender?, address?, emergencyContact?, personalTrainerRequired}`; 409 if email/phone exists |
| POST | /api/public/register/verify | public | `{email, code}` -> login response; creates Member + Member ID, notifies owner |
| GET | /api/me/dashboard | MEMBER | profile, current membership, history, payments, attendance, unread count |
| PUT | /api/me/profile | MEMBER | dateOfBirth, gender, address, emergencyContact |
| POST | /api/me/memberships | MEMBER | `{planId, payOption: CASH|QR}` -> membership in PENDING_PAYMENT |
| POST | /api/me/memberships/{id}/renew | MEMBER | `{planId?}` own memberships only |
| POST | /api/me/memberships/{id}/gateway-order | MEMBER | Razorpay order; 503 if gateway not configured |
| POST | /api/me/trainer-request | MEMBER | request a personal trainer |
| GET | /api/me/qr | MEMBER | gym QR image |
| GET | /api/me/payments/{id}/receipt.pdf | MEMBER | own receipts only (404 otherwise) |
| GET/PATCH | /api/me/notifications | MEMBER | own notifications |
| GET | /api/payments/{id}/receipt.pdf | OWNER, STAFF | staff: only payments they collected |
| POST | /api/webhooks/razorpay | public + HMAC | header `X-Razorpay-Signature`; duplicate events ignored |
| GET/POST/PUT/PATCH | /api/trainers... | GET owner+staff, write OWNER | trainer CRUD |
| GET | /api/trainers/requests | OWNER, STAFF | members who want a trainer and have none |
| POST | /api/members/{id}/trainer | OWNER (STAFF if owner allowed) | `{trainerId}` |

Changed: `POST /api/staff` now takes `email` (no username/password). Settings has `contactPhone, contactEmail, address, staffCanAssignTrainer`.
`PaymentResponse` has `verificationMode` (CASH_CONFIRMED / MANUAL / AUTOMATIC), `verifiedBy`, `gatewayOrderId`, `gatewayPaymentId`.
`MemberRequest/MemberResponse` have `personalTrainerRequired` (+ `trainerId` in responses).
