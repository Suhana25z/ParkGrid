# API reference

All routes below are intended to be called through Gateway port 8080. Supply Authorization: Bearer <JWT> except Auth registration/login and public Parking reads.

## Auth

- POST /api/auth/register — name, email and password; role is always USER.
- POST /api/auth/login — email and password; returns a JWT.
- POST /api/auth/admin/login — login for the environment-bootstrapped ADMIN.
- GET /api/auth/me — current token subject and user profile.

## Parking

- GET /api/parking/zones — configured zones and hourly rate in cents.
- POST /api/parking/zones (ADMIN) — name, location and hourlyRateCents.
- PATCH /api/parking/zones/{zoneId}/tariff (ADMIN) — hourlyRateCents.
- GET /api/parking/zones/{zoneId}/slots — active slots.
- POST /api/parking/slots (ADMIN) — zoneId and label.
- PATCH /api/parking/slots/{slotId} (ADMIN) — active true or false.

## Booking

- GET /api/bookings/availability?slotId=1&startsAt=<ISO-8601>&endsAt=<ISO-8601> — period-specific availability.
- POST /api/bookings — slotId, future startsAt and later endsAt.
- GET /api/bookings — current user's bookings.
- POST /api/bookings/{id}/cancel — cancel a RESERVED booking.
- POST /api/bookings/{id}/check-in — start an ACTIVE session within the reservation.
- POST /api/bookings/{id}/complete — complete the session and receive its generated invoice.
- GET /api/bookings/admin/occupancy (ADMIN) — reserved, active and completed booking counts.

## Billing

- GET /api/billing/invoices/{bookingId} (ADMIN) — invoice by booking.
- GET /api/billing/invoices (ADMIN) — invoice list.
- GET /api/billing/admin/revenue (ADMIN) — invoice count and total revenue in cents.

Billing POST /api/billing/internal/invoices is reserved for authenticated service calls.

## Status codes

- 201 successful user registration, zone/slot creation, or reservation.
- 400 malformed input, invalid time range, or invalid tariff.
- 401 missing, expired, malformed or incorrectly signed JWT.
- 403 valid token with an insufficient role.
- 404 missing slot, zone or booking.
- 409 overlapping reservation or invalid booking state transition.
- 503 required downstream service unavailable.
