# Nescue

**Nescue** ist ein Prototyp für eine Web-App für ein Uni-Projekt.

Das fiktive Unternehmen Shea Sepherd möchte das Meer von herrenlosen Geisternetzen befreien.
Daher soll eine Web-App die Möglichkeit bringen Netze (**n**et) zu retten (r**escue**) (= Nescue).

## Technologien
- Java 25 (Eclipse Temurin)
- Spring Boot 4 (Spring MVC, Thymeleaf, Spring Data JPA, Bean Validation)
- MySQL 8.4
- Maven
- GitHub Actions (CI)

## Technische Voraussetzungen
- JDK 25
- MySQL 8.4

## Getting Started

### Repository klonen
```bash
git clone https://github.com/EfaM/nescue.git
cd nescue
```

### DB - Dump mit Testdaten einspielen
```bash
mysql -u root -p -e "source database/nescue-dump.sql"
```


### Benutzer anlegen
```sql
CREATE USER 'nescue'@'localhost' IDENTIFIED BY 'nescue';
GRANT ALL PRIVILEGES ON nescue.* TO 'nescue'@'localhost';
```
Standardmäßig ist das Passwort "nescue" angelegt.

### Nescue unter Linux/macOS starten
```bash
./mvnw spring-boot:run
```

### Nescue unter Windows starten
```powershell
mvnw.cmd spring-boot:run
```
### Aufruf der Anwendung
Die Anwendung wird via localhost gestartet: http://localhost:8080


### Funktionstest
Zum Testen der Funktionen können beispielsweise folgende bereits angelegte Personen genutzt werden:
- Omar Okcan, +49123321234323 mit passendem Netz: Lat 35.74121 | Long 34.86932
- Zoé Zander, +4978912345678 mit passendem Netz: Lat -59.47323 | Long -64.65780