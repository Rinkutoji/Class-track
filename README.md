# ClassTrack

Student and classroom management system. Current state: **Phase 2 (backend foundation)**.
There are no API endpoints or login yet. Those start in Phase 3.

## ត្រូវមាន

- JDK 21
- Maven 3.9+
- MySQL 8.x

## Setup

1. បង្កើត database និង user ក្នុង `mysql -uroot -p` (ប្តូរ password)៖

```sql
CREATE DATABASE classtrack      CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_as_ci;
CREATE DATABASE classtrack_test CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_as_ci;
CREATE USER 'classtrack'@'localhost' IDENTIFIED BY 'change-me';
GRANT ALL PRIVILEGES ON classtrack.*      TO 'classtrack'@'localhost';
GRANT ALL PRIVILEGES ON classtrack_test.* TO 'classtrack'@'localhost';
```

2. `cd backend` ហើយ `cp .env.example .env` រួចដាក់ password។
3. Test: `mvn test`
4. Run: `mvn spring-boot:run` (port 8080)។ Flyway បង្កើត tables ដោយខ្លួនឯង។

## Check database rules (មិនត្រូវការ Java)

```bash
cd backend
./db-tests/check-constraints.sh -uroot -p
```

វាបង្កើត និងលុប database `classtrack_constraint_check`។ MySQL នឹងសួរ password ច្រើនដង។
ដើម្បីកុំឲ្យសួរ ប្រើ `mysql_config_editor set --user=root --password` ម្ដង ហើយរត់ script ដោយគ្មាន argument។

## Files (backend)

| Path | តួនាទី |
|---|---|
| `pom.xml` | Dependencies: Spring Boot 4.2.0, JPA, Validation, Flyway, MySQL |
| `.env.example` | ឈ្មោះ environment variables |
| `src/main/resources/application.yml` | Datasource, JPA (`validate`), time zone |
| `db/migration/V1..V4` | 28 tables: identity, academic, grading, attendance/system |
| `ClassTrackApplication`, `config/` | Entry point, `Clock` សម្រាប់ Asia/Phnom_Penh |
| `entity/`, `entity/enums/` | JPA entities និង relationships |
| `repository/` | Spring Data repositories |
| `dto/`, `mapper/` | Request/response objects (មិនបញ្ចេញ entity ឬ password hash) |
| `validation/` | Password និង date range rules |
| `exception/` | Error format តែមួយ, មិនបញ្ចេញ stack trace |
| `src/test/` | Validation, error handler និង persistence tests |
| `db-tests/check-constraints.sh` | 22 checks លើ constraint ក្នុង database |

## អ្វីដែលបាន test ហើយ

| ការពិនិត្យ | លទ្ធផល |
|---|---|
| Migration V1-V4 លើ MySQL 8.0.46 | ដំណើរការ, 28 tables |
| Constraint checks | 22 passed, 0 failed |
| `javac` លើ main code ជាមួយ library stubs | គ្មាន error |
| Derived query names ទល់នឹង entity fields | 49 checked, 0 problems |
| Password rules (រត់ផ្ទាល់) | passed |
| `mvn test`, app start, Hibernate validate | **មិនទាន់បានរត់** |
