# Analy

Expense tracker with categories, built with Spring Boot. It runs as a web app in the browser.

## Run

- **VS Code:** open the Run and Debug panel, pick **Analy**, then open http://localhost:8080
- **Terminal:** `mvn spring-boot:run`, then open http://localhost:8080

Demo account: `ChoulongTep` / `ChoulongTep@12345`

Data is saved to `data/analy.json` (not committed to git).

## Project layout

- `src/main/java/com/analy/AnalyApplication.java`: app entry point
- `src/main/java/com/analy/web/AnalyStore.java`: business rules and saving data
- `src/main/java/com/analy/web/ApiController.java`: JSON API used by the page
- `src/main/resources/static/index.html`: the web page
- `src/test/java`: tests (`mvn test`)
