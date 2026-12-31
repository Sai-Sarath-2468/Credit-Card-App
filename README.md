# Credit Card Application System

Spring Boot backend for customer registration, credit card applications, credit rating, and the synthetic card workflow. The application uses Java 21, Spring Data JPA, PostgreSQL, Bean Validation, and Spring Security.

## Run locally

1. Create the PostgreSQL database `credit_card_db`.
2. Copy `backend/.env.example` to `backend/.env` and set the local database password. The application reads configuration from environment variables; it does not load `.env` automatically.
3. From `backend`, set the environment variables and start Spring Boot:

   ```powershell
   $env:DB_URL = "jdbc:postgresql://localhost:5432/credit_card_db"
   $env:DB_USERNAME = "postgres"
   $env:DB_PASSWORD = "your-local-password"
   .\mvnw.cmd spring-boot:run
   ```

   The API listens on port `8081`.

4. Run the test suite from `backend` with `.\mvnw.cmd test`. PostgreSQL-backed tests use the same database environment variables and roll back their test transactions.

Never commit `backend/.env` or real database credentials.

## Run the frontend with the backend

The frontend uses `http://localhost:8081` by default. Start the backend first, then open a second PowerShell window:

```powershell
Set-Location frontend
npm ci
npm run build
npm start
```

Open `http://localhost:4173`. The connected flow registers the customer, submits the application and displays the rating returned with the submission receipt. Applicant submission does not require the backend's developer credentials; reads and administrative changes remain protected by Spring Security.

For the offline mock demo, change `window.API_BASE` to an empty string in `frontend/config.js` and rebuild. Card login, card issuance, PIN delivery and the customer portal remain mock-only because the backend does not expose those application-authentication flows yet.

## Workflow

1. Register a customer with `POST /api/customers` and keep the returned `customerId`.
2. Submit an application with `POST /api/applications`, passing that customer ID, employment information, annual salary, and existing credit card count.
3. A successful submission creates the application and its initial status history, then calculates and stores one credit rating for that application.
4. Use the returned `applicationId` to retrieve the rating, application, or status history. Repeating the rating calculation returns the existing stored result.

Applications retain their own salary, employment, and existing-card-count snapshot. A customer may have multiple applications. The application count is never used as the existing card count.

## API

All responses are JSON. The API base URL is `http://localhost:8081`.

### Customer registration

`POST /api/customers` — creates a customer; returns `201 Created`.

```json
{
  "firstName": "Riya",
  "middleName": "A",
  "lastName": "Shah",
  "mobileNumber": "9876543210",
  "email": "riya@example.test",
  "address": "10 Example Road",
  "pinCode": "560001",
  "aadhaarNumber": "123456789012",
  "panNumber": "ABCDE1234F"
}
```

The response contains the customer ID, name, mobile number, email, address, and PIN code. PAN and Aadhaar are not returned. Duplicate mobile numbers or email addresses return `409 Conflict`; invalid request data returns `400 Bad Request`.

### Applications

`POST /api/applications` — submits an application and triggers its rating; returns `201 Created` with the application details.

```json
{
  "customerId": 1,
  "occupation": "Engineer",
  "designation": "Software Engineer",
  "companyName": "Example Corp",
  "annualSalary": 85000.00,
  "existingCreditCardCount": 1
}
```

`GET /api/applications/{applicationId}` — retrieves one application.

`GET /api/applications/customer/{customerId}` — lists a customer's applications, newest first.

`PATCH /api/applications/{applicationId}/status` — updates status and appends an application history entry.

```json
{
  "status": "UNDER_REVIEW",
  "note": "Income documents are being reviewed"
}
```

Allowed statuses are `SUBMITTED`, `UNDER_REVIEW`, `APPROVED`, and `REJECTED`.

`GET /api/applications/{applicationId}/history` — returns status history in timestamp order.

### Credit rating

`POST /api/ratings/applications/{applicationId}` — calculates and stores a rating if none exists; otherwise returns the stored rating. Returns `200 OK`.

`GET /api/ratings/applications/{applicationId}` — retrieves the stored rating; returns `404 Not Found` if the application has no rating.

Rating response example:

```json
{
  "ratingId": 7,
  "applicationId": 21,
  "customerId": 1,
  "creditScore": 150,
  "outcome": "VISA_CARD",
  "approvedLimit": 10000.00,
  "calculatedAt": "2026-12-31T12:00:00"
}
```

### Credit score rules

Rules are evaluated in this order:

| Condition | Score | Decision | Limit |
| --- | ---: | --- | ---: |
| Existing cards ≥ 2 | 300 | Gold card | $20,000 |
| Otherwise, annual salary > $200,000 | 500 | Platinum card | $40,000 |
| Otherwise, annual salary from $50,000 through $200,000 | 150 | Visa card | $10,000 |
| Otherwise, annual salary below $50,000 | 50 | Additional documents required | — |

So exactly $50,000 and exactly $200,000 receive 150 when the customer has fewer than two existing cards. If the existing card count is at least two, the result is 300 regardless of salary.

## Validation and errors

- Customer mobile numbers must be ten digits and start with 6–9; email, PIN code, PAN, and Aadhaar formats are validated.
- Applications require an existing customer, nonblank employment fields, a positive salary, and a nonnegative existing-card count.
- Application and rating IDs must be positive.
- Invalid input returns `400 Bad Request`; missing customer, application, or requested rating returns `404 Not Found`; duplicate customer details and data conflicts return `409 Conflict`.

## Security

The current `SecurityConfig` permits only customer registration and application submission without authentication. Application/rating reads, status changes and card endpoints remain protected. The submission response includes the new application's rating so the applicant does not need an unauthenticated lookup endpoint. Local CORS is limited to frontend port 4173. Card routes additionally require a trusted `CardPrincipal` with an owner mapping and recent step-up verification. This demo submission flow still needs production-grade abuse controls and an application identity/ownership flow before deployment beyond local development.

## Design notes

- Controllers handle HTTP and DTO validation; services coordinate business operations; repositories perform persistence.
- `CreditScoreCalculator` is a strategy interface. `RuleBasedCreditScoreCalculator` contains the independently testable hackathon rules.
- Spring Data repositories provide the repository pattern; response DTOs use builders where they carry multiple fields.
- Spring-managed services are singleton beans. A factory or adapter is not needed for the current single calculator and local database integration.
- `CreditRatingResult` has a one-to-one relationship with `CreditCardApplication`, ensuring one stored result per application.

## Out of scope and team dependencies

Customer management, application management, credit rating, and the card service module are integrated. The frontend is connected to customer registration and application submission, with the rating returned in the submission receipt. The card workflow remains a synthetic implementation and needs the trusted assessment/ownership/consent mapping, private temporary PIN delivery provider, and agreed authenticated Kafka contract described in [backend/CARD-MODULE.md](backend/CARD-MODULE.md) before shared end-to-end use. No transaction processor is included.
