# Review 2 demonstration script

1. Start with docker compose up --build; wait until all containers are healthy. Open Eureka on port 9000 and point out Auth, Parking, Booking, Billing and Gateway registrations.
2. Import postman/ParkGrid-Review-2.postman_collection.json and set baseUrl to http://localhost:8080.
3. Run Admin Login, then Create Zone and Create Slot. Save the returned zone and slot IDs into the collection variables.
4. Run Register User and User Login. The login request stores the returned token in userToken.
5. Set slotId, reservationStart, and reservationEnd. Run Check Availability and show available=true.
6. Run Reserve Slot. Repeat with the same slot and an overlapping interval; expect HTTP 409. The PostgreSQL-backed concurrency test asserts only one competing transaction commits.
7. Wait until reservationStart, then run Check In and Complete Session. Completion calculates the bill using actual timestamps and the reserved tariff snapshot.
8. Use Admin Login again if needed, then Billing Revenue and Occupancy Statistics to show invoice/revenue and booking status counts.
9. Negative demonstrations: missing JWT (401), USER creating a zone (403), invalid interval (400), unknown slot (404), and a stopped downstream service (503).

Use a disposable local database for the demonstration. Keep real credentials out of screenshots and the Postman collection.

After verifying the single-instance run, demonstrate load balancing with docker compose up --scale parkgrid-booking=2 --scale parkgrid-billing=2. The replicas share each service's database and register under the same Eureka service ID.
