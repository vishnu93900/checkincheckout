# Staff Check-in/Checkout

A Spring Boot website to track staff check-in and checkout events with live location capture.

## Features
- Java Spring Boot backend
- H2 in-memory database
- Modern dark UI with geolocation support
- Activity feed for check-in/checkouts

## Run
1. Install Java 17.
2. Run the application from the project root:
   - If Maven is installed: `mvn spring-boot:run`
   - If not, use the Maven wrapper on Windows: `mvnw.cmd spring-boot:run`
3. Open `http://localhost:8080` in your browser.
4. If needed, access the H2 console at `http://localhost:8080/h2-console`.

## Notes
- Allow browser location access to capture GPS coordinates.
- The UI automatically refreshes activity data every 10 seconds.
