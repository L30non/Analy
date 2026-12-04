# Analy

Expense tracker with categories, built with Spring Boot. It runs as a web app in the browser.

## Requirements

- **JDK 17 or newer** (check with `java -version`). Nothing else: Maven is downloaded automatically by `mvnw`.

## Getting started

```bash
git clone https://github.com/L30non/Analy.git
cd Analy
./mvnw spring-boot:run          # Windows: .\mvnw.cmd spring-boot:run
```

Then open http://localhost:8080 and log in with the demo account `ChoulongTep` / `ChoulongTep@12345`,
or register your own. Stop the app with Ctrl+C.

The first run downloads Maven and the dependencies, so it takes a minute or two.

### In an IDE

- **IntelliJ IDEA:** File → Open → pick the project folder (or `pom.xml`) → "Open as Project".
  Let it import Maven, then run `AnalyApplication`.
- **VS Code:** install the "Extension Pack for Java", open the folder, then in the Run and Debug panel pick **Analy**.
  If you see "cannot be resolved" errors, run **Java: Clean Java Language Server Workspace**.

## Database

Data is saved in a SQLite database at `data/analy.db`, created automatically on first run from
`src/main/resources/schema.sql`. Each person has their own local database; it is not committed to git.
To change the tables, edit `schema.sql` (then delete your local `data/analy.db` so it is recreated).

## Tests

`./mvnw test` (Windows: `.\mvnw.cmd test`). GitHub Actions also builds and tests every push on Windows and Linux.

## Troubleshooting

- **`Port 8080 was already in use`**: another copy is still running. Stop it, or run on another port:
  `./mvnw spring-boot:run -Dspring-boot.run.arguments=--server.port=8081`
- **`mvn` is not recognized**: you don't need Maven installed. Use the wrapper in the project folder instead:
  `.\mvnw.cmd ...` on Windows, `./mvnw ...` on macOS/Linux.
- **`JAVA_HOME not found` / `java` is not recognized**: install JDK 17+ and make sure `java -version` works in a new terminal
  (on Windows, tick "Set JAVA_HOME" in the installer, or set it in System Properties → Environment Variables).
- **`./mvnw: Permission denied`** (macOS/Linux): `chmod +x mvnw`
- **`release version 17 not supported`** or similar: your JDK is too old; install JDK 17+.

## Project layout

- `src/main/java/com/analy/AnalyApplication.java`: app entry point
- `src/main/java/com/analy/service/AnalyService.java`: business rules (from the console version)
- `src/main/java/com/analy/model/`: database entities (`users`, `categories`, `expenses`)
- `src/main/java/com/analy/repository/`: Spring Data JPA repositories
- `src/main/java/com/analy/web/ApiController.java`: JSON API used by the page
- `src/main/resources/schema.sql`: database schema
- `src/main/resources/static/index.html`: the web page
- `src/test/java`: tests
