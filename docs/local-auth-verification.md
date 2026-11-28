# Local startup and authentication verification

## Prerequisites
- Java 17 or newer, Maven wrapper, Node.js compatible with the Vite version in `Frontend/goryde-web/package.json`
- MySQL reachable at localhost:3306, with user `root` and password `123` **for the current repository defaults only**. Change these credentials outside a disposable development setup.
- The four databases `goryde_auth`, `goryde_driver`, `goryde_ride`, and `goryde_payment` must be accessible to the MySQL user. The JDBC URLs request automatic database creation, but the user needs CREATE permission.
- Ports 8761, 8080, 8081, 8082, 8083, 8084 and 5173 must be free.

## Compile and run unit tests

From Windows PowerShell in `Backend`:

```powershell
$services = @('eureka-server','auth-service','driver-service','ride-service','payment-service','api-gateway')
foreach ($service in $services) {
  Push-Location $service
  try {
    ..\mvnw.cmd clean test
    if ($LASTEXITCODE -ne 0) { throw "Tests failed in $service" }
  } finally { Pop-Location }
}
```

## Start services in separate terminal windows
Run `..\mvnw.cmd spring-boot:run` from each service directory in this order:
1. `Backend/eureka-server` (http://localhost:8761)
2. `Backend/auth-service` (8084)
3. `Backend/driver-service` (8082)
4. `Backend/ride-service` (8081)
5. `Backend/payment-service` (8083)
6. `Backend/api-gateway` (8080)

After starting Eureka, check its dashboard at http://localhost:8761 and confirm the five clients register. A gateway 503 or connection refused usually indicates an unavailable upstream service or missing Eureka registration.

Start frontend in `Frontend/goryde-web`:
```powershell
npm ci
$env:VITE_API_BASE_URL = 'http://localhost:8080'
npm run dev
```

## Registration / login smoke test
Use the gateway, not direct microservice ports.

```powershell
$signup = @{ name='Demo Driver'; email='demo.driver@example.com'; password='DemoPassword123'; role='DRIVER' } | ConvertTo-Json
$registered = Invoke-RestMethod -Method Post -Uri 'http://localhost:8080/api/auth/register' -ContentType 'application/json' -Body $signup
$login = @{ email='demo.driver@example.com'; password='DemoPassword123' } | ConvertTo-Json
$session = Invoke-RestMethod -Method Post -Uri 'http://localhost:8080/api/auth/login' -ContentType 'application/json' -Body $login
$headers = @{ Authorization = "Bearer $($session.token)" }
Invoke-RestMethod -Uri 'http://localhost:8080/api/auth/me' -Headers $headers
```

Registration intentionally returns user info without a JWT; the subsequent login returns the JWT. Passwords are BCrypt-hashed in the `goryde_auth.users` database. Do not print or commit real tokens or database passwords.

## Driver onboarding smoke test
A newly registered DRIVER does not yet have a driver profile. `GET /api/drivers/me` returns 404 until the user saves the profile. The frontend now offers an onboarding form after that 404.

To test through PowerShell:
```powershell
$driver = @{ name='Demo Driver'; email='demo.driver@example.com'; phone='5550100'; vehicleDetails='Sedan'; latitude=16.50; longitude=80.65 } | ConvertTo-Json
Invoke-RestMethod -Method Post -Uri 'http://localhost:8080/api/drivers' -Headers $headers -ContentType 'application/json' -Body $driver
Invoke-RestMethod -Uri 'http://localhost:8080/api/drivers/me' -Headers $headers
```

The second POST with the same account should fail because a driver profile already exists. Only authenticated DRIVER accounts may create driver profiles.

## Diagnosing failures
- **Registration 500**: inspect the **auth-service** stack trace. Verify MySQL authentication and schema permissions. The gateway error is only a wrapper, not the root cause.
- **401**: check login credentials, JWT expiration, and the Authorization header.
- **403**: check the authenticated role.
- **404 at /api/drivers/me**: the account exists but its driver profile has not been created.
- **503**: check Eureka and upstream service registration.
- **CORS / network error**: ensure the frontend uses `VITE_API_BASE_URL=http://localhost:8080` and runs at the origin allowed by the gateway (`http://localhost:5173`).

## Security work remaining
The committed `application.yml` defaults include a demo MySQL password and a static JWT secret. Do not deploy this configuration to a shared or production environment. Externalize credentials, rotate the JWT secret, restrict direct access to microservices and internal endpoints, and consider HttpOnly cookies / a well-designed session strategy instead of storing long-lived JWTs in localStorage.

The commands above are a verification runbook, **not** evidence that all six services passed local integration tests.
