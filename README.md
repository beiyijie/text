# ApiTestForge

ApiTestForge is an interface testing platform MVP.

## MVP Scope

- Login with JWT authentication.
- Project and environment management.
- Swagger/OpenAPI import.
- Interface browsing.
- Test case management.
- Rule-based or AI-ready case generation.
- Single case and single interface execution.
- Run history and reports.

## Local Development

Prepare MySQL:

```bash
mysql -uroot -proot < backend/src/main/resources/db/schema.sql
mysql -uroot -proot < backend/src/main/resources/db/seed.sql
```

Backend:

```bash
cd backend
mvn spring-boot:run
```

Frontend:

```bash
cd frontend
npm install
npm run dev
```

The frontend development server runs at `http://localhost:5173`.

Default login:

```text
username: admin
password: admin123
```

The backend reads MySQL from `backend/src/main/resources/application.yml`. For a different local database account, update `spring.datasource.username` and `spring.datasource.password`.
