# UserService mit Spring Cloud Function

Java 25, Spring Boot 4.2.1, Spring Cloud 2026.0.1 und Spring Cloud Function 5.1.1. Der lokale Start benötigt Docker Compose und ein JDK 25. Maven kommt über den Wrapper. Verwende für die Demo erfundene Daten.

## Lokale Konfiguration

Die persönliche Datei `.env` liegt neben der `pom.xml` und wird von Git ignoriert. Nach dem Klonen kannst du sie im Projektterminal mit `cp -n .env.example .env` anlegen. Ohne Datei gelten die Standardwerte. Spring Boot liest die Datei beim Start über den Config-Import als Properties. Docker Compose nutzt sie zur Variablenersetzung. Verwende einfache Zeilen im Format `NAME=Wert` ohne Anführungszeichen oder `export`. Setze in IntelliJ das Arbeitsverzeichnis auf den Projektordner. Bereits gesetzte Umgebungsvariablen haben Vorrang.

| Variable | Standard | Verwendung |
|---|---|---|
| SPRING_PROFILES_ACTIVE | local | Lokale Ausführung. In Lambda setzt SAM das Profil aws. |
| SERVER_PORT | 8080 | Spring-Webserver. Bei Änderung auch `@base` in requests.http anpassen. |
| USERS_TABLE | users | Name der automatisch angelegten lokalen Tabelle |
| DYNAMODB_PORT | 8000 | Host-Port für Docker und Spring. Der Container verwendet intern weiter Port 8000. |
| DYNAMODB_ENDPOINT | http://127.0.0.1:${DYNAMODB_PORT} | Lokaler SDK-Endpunkt, der den Host-Port übernimmt |
| DYNAMODB_REGION | us-east-1 | Region für die lokale SDK-Signierung |

Nach Änderungen Spring neu starten. Bei Änderung des Datenbankports zuvor `docker compose up -d` ausführen. Beim Neuerstellen des Containers gehen die In-Memory-Daten verloren. Für die lokale Demo sind keine echten AWS-Schlüssel erforderlich. Das Lambda-Paket enthält die lokale Datei nicht.

## Lokal mit IntelliJ

1. Diesen Ordner in IntelliJ öffnen. Im Maven-Fenster „Reload All Maven Projects“ anklicken. Als Project SDK und Maven-JDK 25 wählen.
2. Im Projektterminal `docker compose up -d` ausführen. Mit `docker compose logs dynamodb` den Start auf Port 8000 prüfen.
3. `demo.users.UserServiceApplication` mit dem grünen Pfeil starten. Alternativ `./mvnw spring-boot:run` ausführen. Das Standardprofil local legt die Tabelle users bei Bedarf automatisch an. Die lokale Konfiguration verwendet Dummy-Zugangsdaten.
4. In `requests.http` die Anfragen von oben nach unten starten. Das Skript merkt sich die neue ID. Alternativ die Beispiele unten verwenden.
5. Spring stoppen und `docker compose down` ausführen. Ein Neustart von Spring allein erhält die Daten. Durch Stoppen des Datenbankcontainers gehen alle lokalen Testdaten verloren.

```bash
curl http://127.0.0.1:8080/helloUser/Anna
curl -H 'Content-Type: application/json' -d '{"name":" Anna ","email":"ANNA@example.com"}' http://127.0.0.1:8080/createUser
curl http://127.0.0.1:8080/getUsers
```

| Methode | Pfad | Ergebnis |
|---|---|---|
| GET | /helloUser/Anna | Hello Anna |
| POST | /createUser | 200 mit UUID, Name und normalisierter E-Mail, bei ungültigen Feldern 400 |
| GET | /getUser/{userId} | 200 oder 404 |
| GET | /getUsers | Supplier liefert die Liste der Benutzer |
| DELETE | /deleteUser/{userId} | Consumer löscht den Benutzer, 204 oder 404 |

## Code für die Präsentation

Die Packages liegen unter `src/main/java/demo/users`.

- `function/UserFunctions` stellt Beans bereit. Der FunctionCatalog verkettet `validateUser|normalizeEmail|saveUser`. Die einzelnen Schritte sind nicht als öffentliche HTTP-Operationen vorgesehen.
- `dto/CreateUserRequest` beschreibt die Eingabe. `model/User` enthält zusätzlich die ID.
- `service/UserService` validiert, trimmt und normalisiert die E-Mail-Adresse. Jeder POST erzeugt eine neue UUID. Es gibt keine Prüfung auf doppelte E-Mail-Adressen.
- `repository/UserRepository` beschreibt die Datenzugriffe. `DynamoDbUserRepository` implementiert sie. Der vollständige Scan für die Liste ist für kleine Demodatensätze gedacht.
- `config/DatabaseConfig` trennt den lokalen Client vom AWS-Client. `web/UserErrors` wandelt lokale Fehler in HTTP-Antworten um.
- `aws/GatewayFunctions` übersetzt REST-Proxy-Events. `aws/NativeHelloHandler` dient als Vergleich ohne Spring-Start.

`./mvnw test` startet die Tests mit Testprofil und Mocks ohne Docker. Für eine Live-Demo beim Aufruf von createUser einen Breakpoint in UserService.save setzen und die generierte ID zeigen.

## Optionales AWS-Deployment

Ein Deployment kann Kosten verursachen. Die lokale Demo benötigt kein AWS-Konto. Die folgenden Schritte setzen eine im Lab zugelassene Region, AWS CLI, SAM CLI und eine vorhandene Lambda-Ausführungsrolle voraus. Die Rolle muss von Lambda angenommen werden können und Logs sowie `dynamodb:GetItem`, `dynamodb:PutItem`, `dynamodb:Scan` und `dynamodb:DeleteItem` für die Tabelle erlauben. Die bereitstellende Identität benötigt unter anderem iam:PassRole. Die Rolle kann je nach Lab unterschiedlich heißen.

Für den Java-Build benötigt SAM das Kommando `mvn` im PATH und JDK 25. Prüfe beides mit `mvn -v`. Starte den Build im Projektverzeichnis.

```bash
sam validate --lint
sam build
sam deploy --guided
```

`CodeUri: .` verweist auf das Maven-Projekt. SAM kompiliert den Code und legt die Pakete aller sechs Funktionen sowie das generierte Template unter `.aws-sam/build/` ab. Der AWS-Adapter gehört zu den normalen Maven-Abhängigkeiten. Die Spring-Profile `local` und `aws` wählen weiterhin erst zur Laufzeit die Konfiguration aus.

Beim ersten Deployment die vollständige ARN der im Lab erlaubten Rolle als ExecutionRoleArn angeben. Vor der Bestätigung das Change Set prüfen. Mit gespeicherter SAM-Konfiguration reicht nach Änderungen:

```bash
sam build && sam deploy
```

Beim Deployment das von SAM erstellte Build-Template verwenden. Kein `--template-file template.yaml` angeben, da die Quelldatei auf das Projektverzeichnis zeigt.

Der Stack umfasst die DynamoDB-Tabelle, eine mit AWS IAM geschützte REST-API und sechs Lambda-Funktionen. Die Ausgabe UsersUrl enthält den Pfad /Prod/users. Verwende in Postman AWS Signature mit Service execute-api, Lab-Region und aktuellen temporären Zugangsdaten inklusive Session Token. Die aufrufende Identität benötigt execute-api:Invoke. Keine Zugangsdaten im Projekt speichern.

| Methode | URL | Lambda | Testevent | Ergebnis |
|---|---|---|---|---|
| POST | `UsersUrl` | CreateUser | `events/create.json` | 201 mit neuer ID |
| GET | `UsersUrl` | GetUsers | `events/list.json` | 200 mit Liste, ggf. `[]` |
| GET | `UsersUrl/{id}` | GetUser | `events/get.json` | 200 oder 404 |
| DELETE | `UsersUrl/{id}` | DeleteUser | `events/delete.json` | 204 ohne Inhalt oder 404 |

Für direkte Lambda-Tests simulieren die Dateien in `events/` die API-Gateway-Events. Ersetze in get.json und delete.json beide Vorkommen von DEINE-ID durch die userId des neu angelegten Testbenutzers. GET und DELETE lesen die ID aus `pathParameters.id`. Fehlt sie im Event, antwortet der Handler mit 400. Nach dem Löschen liefert ein erneuter Abruf dieser ID 404.

- Die beiden Hello-Funktionen haben keine API-Routen. Für einen Vergleich die Namen aus den Stack-Ausgaben SpringHelloName und NativeHelloName einsetzen.

```bash
python3 scripts/compare.py SPRING_FUNCTION_NAME NATIVE_FUNCTION_NAME > target/vergleich.csv
```

Das Skript macht insgesamt zehn kostenpflichtige bzw. auf das Kontingent angerechnete Lambda-Aufrufe und liest die REPORT-Zeilen aus den Textlogs. Beide Handler erhalten denselben JSON-String und nutzen dasselbe Deployment-Paket. Das isoliert den Unterschied beim Framework-Start, vergleicht aber keine minimierten Paketgrößen. Eine vorhandene Init Duration kennzeichnet eine gemeldete Initialisierung. Der erste Aufruf ist nicht zwingend kalt. Für belastbare Aussagen mehrere Messreihen durchführen.

Nach dem Seminar `sam delete --stack-name DEIN-STACKNAME` ausführen, sofern auch die Tabellendaten gelöscht werden dürfen. Verbleibende Loggruppen und S3-Artefakte prüfen.
