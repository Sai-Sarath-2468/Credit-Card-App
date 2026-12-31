# Card module integration

This branch contains a synthetic card workflow for fictional local demo data. It is not a banking service.

## Local full demo

From the repository root, start the backend in PowerShell with `Set-Location backend; .\run-demo.ps1`. It listens on port 8082 and uses a persistent local H2 file under `.local-demo`. The script creates a random stable PIN pepper there, and Git ignores that directory. Start the frontend separately with `Set-Location frontend; npm start`, then open `http://localhost:4173`.

## Connected flow

- Registration stores a BCrypt password and a server-generated random owner reference with the customer. Application reads and card operations check the authenticated session against that owner reference.
- The rating attached to the saved application determines the offer. The customer explicitly accepts that exact type; the acceptance is persisted before the internal issuance service runs.
- The session principal implements `CardPrincipal`. Login and password re-verification set the recent identity verification time used for activation and deactivation.
- Browser sessions use cookies and CSRF tokens. The frontend does not ask for Spring developer credentials.
- The temporary activation PIN is generated and hashed by the backend, then retained in process memory under its card owner. Its authenticated owner can read it once. If it is not read before a backend restart, the pending card needs a recovery flow.
- Score 50 remains in the documents-required state and does not issue a card. Issuance uses one card per application.

## Remaining deployment work

The local PIN channel is a presentation adapter, not durable delivery. Replace it with an agreed private delivery provider and add a recovery process before deploying beyond the fictional demo. Customer email ownership and submitted KYC data are not externally verified. The Kafka assessment/message contract, broker security, durable retry/outbox behavior, and approval of limit or upgrade requests are also not configured. No transaction processor or production banking certification is included.

For a PostgreSQL profile, set `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` and a stable, random `CARD_PIN_PEPPER` in the backend process environment. Keep secrets outside source control, review schema changes before using existing data, and keep SQL bind logging off.
