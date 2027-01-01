# ClassTrack

Student and classroom management system. Current state: **Phase 4 (admin modules)**.
Login, roles, access rules and the administrator pages work. Teacher and student modules come in Phases 5-6.

## ត្រូវមាន

- JDK 21 និង Maven 3.9+
- MySQL 8.x (**មិនប្រើ XAMPP**៖ XAMPP ភ្ជាប់មកជាមួយ MariaDB ដែល project នេះមិន support)។
  លើ macOS: `brew install mysql && brew services start mysql`។ បើ XAMPP MySQL កំពុង run ត្រូវ stop សិន
  ព្រោះវាប្រើ port 3306 ដូចគ្នា។
- Node.js 22.22.2+ ឬ 24.15+

## Setup

1. បង្កើត database និង user ក្នុង `mysql -uroot -p` (ប្តូរ password)៖

```sql
CREATE DATABASE classtrack      CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_as_ci;
CREATE DATABASE classtrack_test CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_as_ci;
CREATE USER 'classtrack'@'localhost' IDENTIFIED BY 'change-me';
GRANT ALL PRIVILEGES ON classtrack.*      TO 'classtrack'@'localhost';
GRANT ALL PRIVILEGES ON classtrack_test.* TO 'classtrack'@'localhost';
```

2. `cd backend` ហើយ `cp .env.example .env` រួចបំពេញ៖

| Variable | ត្រូវដាក់អ្វី |
|---|---|
| `DB_PASSWORD` | password របស់ database user |
| `JWT_SECRET` | យ៉ាងតិច 32 bytes, បង្កើតដោយ `openssl rand -base64 48` |
| `ADMIN_USERNAME`, `ADMIN_INITIAL_PASSWORD` | គណនី ADMIN ដំបូង (8+ តួ មានអក្សរ និងលេខ) ត្រូវប្តូរនៅ login ដំបូង |
| `COOKIE_SECURE` | `false` សម្រាប់ local `http://localhost` ប៉ុណ្ណោះ |

## Run

```bash
# terminal 1
cd backend
mvn spring-boot:run          # http://localhost:8080

# terminal 2
cd frontend
npm ci
npm run dev                  # http://localhost:5173
```

API documentation: http://localhost:8080/swagger-ui.html

## Admin

Login ជា admin រួចធ្វើតាមលំដាប់៖

1. **Academic years**: បន្ថែមឆ្នាំសិក្សា ហើយ Activate (active បានតែមួយឆ្នាំ)។
2. **Teachers** និង **Students**: បង្កើតគណនី និងប្រាប់ temporary password ទៅម្ចាស់គណនី។
   Student login ដោយ student code។
3. **Classes**: បង្កើតថ្នាក់ ជ្រើស homeroom teacher ហើយ add student។

ច្បាប់ដែល backend ពិនិត្យ៖

- Student មួយមានថ្នាក់ active តែមួយក្នុងមួយឆ្នាំ។ Move ឬ Withdraw មិនលុបប្រវត្តិចាស់ទេ។
- ឆ្នាំដែល Close ហើយ កែមិនបាន (Reopen បានបើបិទច្រឡំ)។
- Deactivate ឬ reset password នឹង sign out គណនីនោះ។ គណនី admin កែពីទំព័រទាំងនេះមិនបាន។

### សាក role ទាំង ៣

បង្កើត teacher និង student ពីទំព័រ admin ឬដាក់ `DEMO_PASSWORD` ក្នុង `.env`
រួចរត់ backend ជាមួយ profile `demo` (សម្រាប់ development ប៉ុណ្ណោះ)៖

```bash
mvn spring-boot:run -Dspring-boot.run.profiles=demo
```

| Role | Username | Password |
|---|---|---|
| Admin | `ADMIN_USERNAME` | `ADMIN_INITIAL_PASSWORD` |
| Teacher | `teacher1` | `DEMO_PASSWORD` |
| Student | `S001` | `DEMO_PASSWORD` |

## Security

- Access token (JWT, 15 នាទី) ទុកក្នុង memory របស់ browser ប៉ុណ្ណោះ។
- Refresh token ទុកក្នុង httpOnly, SameSite=Strict cookie។ Database ទុកតែ hash ហើយ token ត្រូវប្តូរថ្មីរាល់ពេលប្រើ។
- បន្ទាប់ពី sign out access token ដែលបានចេញរួច នៅប្រើបានរហូតដល់ផុតកំណត់ (មិនលើស 15 នាទី)។
- ពេល reset password ប្តូរ password ឬ deactivate គណនី access token ចាស់ទាំងអស់ឈប់ប្រើបានភ្លាមៗ (`users.token_version`)។
  គណនីដែលត្រូវបានបិទ (inactive) ត្រូវបានបដិសេធភ្លាម។
- ប្រើ refresh token ចាស់ក្រោយ 30 វិនាទី នឹងបញ្ចប់ session ទាំងអស់របស់គណនីនោះ។
- Login ខុស ៥ ដង (username + address) ឬ ១០០ ដង (address) ត្រូវរង់ចាំ 15 នាទី។ ចំនួននេះទុកក្នុង memory
  ដូច្នេះវា reset ពេល restart។
- Backend ពិនិត្យសិទ្ធិគ្រប់ request។ ការលាក់ page ក្នុង frontend គ្រាន់តែសម្រាប់ UI។
- ពេល deploy: ប្រើ HTTPS, ទុក `COOKIE_SECURE=true`, កុំបើក profile `demo`, ហើយបើមាន reverse proxy
  ដាក់ `FORWARD_HEADERS_STRATEGY=native`។ អាចបិទ Swagger ដោយ `SWAGGER_ENABLED=false`។

## Test

```bash
cd backend  && mvn test      # ប្រើ database classtrack_test
cd frontend && npm test
```

Browser tests (`npm run e2e`) ត្រូវការ backend រត់ជាមួយ profile `demo` លើ database ទទេ,
`COOKIE_SECURE=false`, environment variables `ADMIN_USERNAME`, `ADMIN_INITIAL_PASSWORD`, `DEMO_PASSWORD`
ក្នុង terminal ដែលរត់ test ហើយ `npx playwright install chromium` ម្ដង។

GitHub Actions (`.github/workflows/ci.yml`) រត់ test ទាំង ៣ ប្រភេទដោយស្វ័យប្រវត្តិ។

Check database rules ដោយមិនត្រូវការ Java៖ `cd backend && ./db-tests/check-constraints.sh -uroot -p`

## Code map

| Path | តួនាទី |
|---|---|
| `backend/.../security/` | JWT, Spring Security, `AccessPolicy` (អ្នកណាមើលអ្វីបាន), attempt limiter |
| `backend/.../service/` | Business logic។ `YearGuard` ការពារការកែឆ្នាំសិក្សា, `AccountService` សម្រាប់គណនី |
| `backend/.../controller/` | `/api/v1/` `auth`, `teachers`, `students`, `users`, `academic-years`, `classes`, `enrollments` |
| `backend/.../config/` | Admin bootstrap, demo accounts, OpenAPI, `Clock` |
| `backend/.../entity, repository, dto, mapper, validation, exception` | Data layer និង error format |
| `backend/src/main/resources/db/migration/` | Flyway `V1`-`V6` |
| `frontend/src/services/` | API client (refresh ដោយស្វ័យប្រវត្តិ), auth និង admin calls |
| `frontend/src/components/RecordForm.jsx` | Form រួមសម្រាប់ admin pages |
| `frontend/src/contexts, routes, pages` | Auth state, protected routes, screens |
