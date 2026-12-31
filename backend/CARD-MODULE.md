# Card module integration guide

This branch implements Member 3's synthetic card workflow. Use test data only. No card activation,
account ownership mapping, third-party delivery or customer consent may be inferred from a request header.

## Run and test from PowerShell

From the repository root with JDK 21 or a compatible JDK installed:

```powershell
Set-Location backend
.\mvnw.cmd clean test
.\mvnw.cmd package
```

Tests use H2 and an embedded Kafka broker. Allow local loopback connections. To exercise the full
simulated customer journey without any external credentials, run
` .\mvnw.cmd "-Dtest=CardLifecycleTest" test `. Its test identity and PIN channel exist only in tests.

For the server, prepare a dedicated local PostgreSQL database. Supply SPRING_DATASOURCE_URL,
SPRING_DATASOURCE_USERNAME and SPRING_DATASOURCE_PASSWORD through your local environment.
For a new, disposable development database set SPRING_JPA_HIBERNATE_DDLAUTO to update.
Review schema changes with the team before using an existing database. Existing rows need distinct
application references and valid owners before adding required columns. Keep SQL bind logging off.
Set CARD_PIN_PEPPER to a stable, randomly generated 32–64 printable ASCII character secret without spaces.
Keep it outside the repository. Changing it invalidates existing PINs.

Start with ` .\mvnw.cmd spring-boot:run `. Open
[Swagger UI](http://localhost:8080/card-docs/index.html) after signing in. The local definition is
[openapi.json](src/main/resources/static/card-docs/openapi.json). The UI obtains a CSRF token
from GET /card-docs/csrf for writes. Use only synthetic inputs as the UI can display submitted requests.
Start with GET /api/cards, select Try it out, then Execute. Use the returned id for subsequent calls.
A default Spring login can read documentation but cannot operate on customer cards.

## Required adapters before a shared demo

Review of backend-dev at b1de985 found Customer.customerId (Long), but no authenticated customer
principal or assessment contract. Agree on how that ID maps to the opaque owner reference before
connecting the modules. Never derive ownership from an email address or a caller-provided ID.
That branch disables global CSRF and does not supply a sign-in mechanism. The card servlet filter
adds session CSRF protection for card routes when the security chain has not supplied it. The shared
application still needs authentication before its documentation and APIs can be used.
The card exception advice runs ahead of the shared customer-specific error responses.

- Authentication must supply a trusted CardPrincipal with the same opaque ownerRef as the assessment
  adapter and an identityVerifiedAt instant from a real step-up check. Anonymous and unmapped users
  cannot access card data. The frontend must send the authenticated session and CSRF token.
- Member 2 must confirm stable, unique application identifiers, ownership, credit score and verified
  acceptance of the exact offer. These references are local strings of at most 128 characters.
  The module assumes one issued card per application. Do not expose CardIssuanceService as a public
  endpoint. The application flow should prompt for consent or documents and resubmit verified input.
- Provide a TemporaryPinDelivery bean for private delivery after commit. Issuance fails closed when
  the bean or PIN secret is missing. If delivery fails after commit, the card remains pending.
  Arrange a verified recovery or reissue process before rollout. Replaying issuance will not resend a PIN.
- For Kafka, implement CardEventContract with agreed authenticated message handling, consent checks,
  output topics, keys and serialization. Set spring.kafka.bootstrap-servers, card.kafka.assessments,
  card.kafka.group and card.kafka.enabled=true only after agreeing on these and broker security.
  The bridge currently uses String keys and values. Test topics and payloads define no shared contract.
  Map NEEDS_DOCUMENTS, NEEDS_ACCEPTANCE, ISSUED and ALREADY_ISSUED with the application team.
  Consumers should deduplicate using application references and audit IDs. Status messages are sent
  after commit. Delivery across outages requires a durable retry strategy such as a transactional outbox.
  Do not log assessment bodies or raw provider errors.
- Limit and upgrade requests store one pending target each. The approving team must agree on decision
  events and who applies them. Deactivation clears pending targets. No transaction processor is included.

## Simulation decisions

Scores 500, 300 and 150 offer Platinum (USD 40,000), Gold (USD 20,000) and Visa (USD 10,000).
Score 50 requests documents. Other scores are rejected. Card numbers use a synthetic 0000 prefix.
Cards expire after three years. Activation requires a temporary six-digit PIN less than 24 hours old.
Activation and deactivation require identity verification within five minutes. Three failed PIN checks
trigger a 15-minute cooldown. All channels start disabled. Blocking hides enabled settings until unblock.

Before deployment, validate PostgreSQL migrations, concurrent delivery, authorization and recovery with
the shared services. This hackathon implementation has no production banking compliance certification.
