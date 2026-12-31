# Grove Credit Card Demo

A Spring Boot and React demo with a real persistent backend. Applications, ratings, account sign-in, offer acceptance, synthetic card issuance, activation, and card controls use backend APIs. Use fictional customer details only; this is not a banking service.

## Run the complete local demo

Start the backend in PowerShell:

```powershell
Set-Location backend
.\run-demo.ps1
```

The script starts Spring Boot on port `8082`, creates a local H2 database under `backend/.local-demo`, and makes a random PIN pepper for the local run. The database and secret are ignored by Git.

In another PowerShell window, start the frontend:

```powershell
Set-Location frontend
npm start
```

Open [http://localhost:4173](http://localhost:4173). Submit an application with fictional data and create its customer password. The backend saves the application and rating. The dashboard then lets the signed-in customer accept the exact offered card, issue it, reveal its temporary PIN once, activate it with a new six-digit PIN, and use the available card controls.

To reset local demo data, stop Spring Boot and remove `backend/.local-demo`. The next start creates an empty database and new PIN pepper.

## Backend and security

- Customer passwords are BCrypt hashed. A random owner reference is generated server-side and stored with each customer.
- Browser sessions use an HTTP-only session cookie and CSRF protection. The frontend does not request developer credentials.
- Offer acceptance is saved with the exact card type before issuance. Card endpoints authorize against the signed-in owner reference.
- The activation PIN is generated and hashed by the backend, then stored in memory for one-time reveal to its authenticated owner. The card itself and account state persist in H2; an unviewed PIN is lost if the backend process restarts.
- Local applications and cards are synthetic. KYC fields are format-checked only; no government identity checks, payment processing, or production banking controls are provided.

For the PostgreSQL configuration, set `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, and `CARD_PIN_PEPPER` in the backend process environment, then run `.\mvnw.cmd spring-boot:run`. Keep the PIN pepper stable and outside the repository. Review schema changes before using an existing database.

## Credit score rules

Rules are evaluated in this order:

| Condition | Score | Decision | Limit |
| --- | ---: | --- | ---: |
| Existing cards ≥ 2 | 300 | Gold card | $20,000 |
| Otherwise, annual salary > $200,000 | 500 | Platinum card | $40,000 |
| Otherwise, annual salary from $50,000 through $200,000 | 150 | Visa card | $10,000 |
| Otherwise, annual salary below $50,000 | 50 | Additional documents required | — |

If the customer has at least two existing cards, the score is 300 regardless of salary.
