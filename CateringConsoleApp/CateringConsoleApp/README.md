# Online Event Catering and Booking System (PF201 - OOP, IT2F)

Console app: Java 17 + SQLite (JDBC) + Maven. Single entry point: `com.yourdomain.Main`.

## Run in IntelliJ IDEA
1. Unzip, then File > Open and select the `CateringConsoleApp` folder (the one with pom.xml). Choose "Open as Project" / "Trust Project".
2. Wait for Maven to download `sqlite-jdbc` (needs internet; or click the Maven "Reload" button).
3. File > Project Structure > Project SDK: JDK 17 or newer.
4. Press the green Run button on the `Main` configuration (or right-click Main.java > Run).
   Type in the Run window at the bottom to answer the prompts.

Terminal alternative: `mvn compile exec:java`

`catering.db` is created automatically on first run (DatabaseInitializer).

## Demo accounts
| Username | Password | Role | Status |
|---|---|---|---|
| admin | admin123 | ADMIN | APPROVED |
| staff1 | staff123 | STAFF | APPROVED |
| customer1 | cust123 | CUSTOMER | APPROVED |
| maria.santos / juan.delacruz | pass1234 | CUSTOMER | PENDING |
| ana.reyes | pass1234 | STAFF | PENDING |

## Deliverable 5 screenshots
1. Login as `admin` -> option 2 (View Pending) -> option 3 (Approve) -> enter an ID -> success message.
2. Open `catering.db` in DB Browser / SQLite Studio -> `users` table -> status is now APPROVED.
