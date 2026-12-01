# Analy

Expense tracker with categories, built with Spring Boot. It runs as a web app in the browser.

## Run

- **VS Code:** open the Run and Debug panel, pick **Analy**, then open http://localhost:8080
- **Terminal:** `mvn spring-boot:run`, then open http://localhost:8080

Demo account: `ChoulongTep` / `ChoulongTep@12345`

Data is saved in a SQLite database at `data/analy.db`, created automatically on first run from
`src/main/resources/schema.sql` (the database file is not committed to git; change the schema in `schema.sql`).
In IntelliJ, open the folder and let it import `pom.xml` as a Maven project.

## Project layout

- `src/main/java/com/analy/AnalyApplication.java`: app entry point
- `src/main/java/com/analy/service/AnalyService.java`: business rules (from the console version)
- `src/main/java/com/analy/model/`: database entities (`users`, `categories`, `expenses`)
- `src/main/java/com/analy/repository/`: Spring Data JPA repositories
- `src/main/resources/schema.sql`: database schema
- `src/main/java/com/analy/web/ApiController.java`: JSON API used by the page
- `src/main/resources/static/index.html`: the web page
- `src/test/java`: tests (`mvn test`)
