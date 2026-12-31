# Grove Bank | React hackathon prototype

From the frontend directory run **npm ci** and **npm run build**, then open **index.html** in Edge or Chrome. The bundle includes React, local fonts and the mock services. Once built, the app runs offline without a server, email account or API key. Do not enter real personal information. This educational simulation uses fictional data and in-memory credentials. Refresh resets applications, audits and account changes. Only the theme preference persists. No email leaves the browser.

## Demo in five minutes

1. **Apply now** with Sam Test, 0000000000, sam@example.com, Student, $250,000, zero cards, Sample Street, 123456 and PAN MOCKE1005E. Check the masked review and submit once.
2. Choose **Continue to login** and expand **Open simulated email**. Copy the temporary password. Use the same email address as your username. After login, expand the new simulated email for a six-digit OTP. The OTP expires after 120 seconds. Three incorrect attempts require a resend. Resending replaces the previous code. Use Simulate OTP expiry to demonstrate recovery. Replace the password with a different 8–100 character string with uppercase, lowercase and a digit, for example Fictional123.
3. Compare offers, change your spending preference and confirm one available card. Reveal the number, note the temporary PIN and choose **Set up PIN**. Enter the same identity type and original document number. Confirm a different four-digit PIN. The activated account can sign in with either credential pair.
4. For instant access use **Customer login → Try Demo Account**. The seeded Alex Morgan account uses alex@example.com and Grove123! or 0000111122223333 and PIN 2468. Use PAN ABCDE1234F for PIN changes. These are public fixtures. The shortcut opens preverified fictional scenarios only, never a submitted account.
5. The login screen includes a delay switch (850 ms per request) and a single failed request. Retry to recover. Settings → Security can expire a session. Normal expiry follows 30 minutes of API inactivity. Refreshing also clears mock data.

## Judges' configuration

Edit config.js and reload before applying. Keep window.API_BASE empty. Set window.GROVE_POLICY to 'extended' (default) or 'exact'. The policy is applied at assessment and rechecked at issuance. The mock service uses a stored bank score in {50,150,300,500} first. It never converts a bureau score. Otherwise it uses the matched record's card count, falling back to the declared count without a match. A count of two or more overrides income.

|Calculation rule in priority order|Bank points|Exact policy|Extended policy|
|---|---:|---|---|
|2+ cards|300|Gold|Gold, Visa|
|Income greater than $200,000|500|Platinum|Platinum, Gold, Visa|
|Income $50,000 through $200,000 inclusive|150|Visa|Visa|
|Income below $50,000|50|Documents required|Documents required|

Maximum limits are $40,000 for Platinum, $20,000 for Gold and $10,000 for Visa. An explicit rejection fixture supersedes offers. No rejection score threshold is assumed. No document follow-up or physical delivery is implemented.

|Fictional document|Expected assessment|
|---|---|
|PAN MOCKE1005E|No record. Vary income and count to test each rule.|
|PAN MOCKA1001A|Bureau 782 and explicitly stored bank 500, even with low income.|
|PAN MOCKB1002B|Bureau 612 and stored bank 150 despite two cards.|
|PAN MOCKC1003C|Two cards, no bank score. Calculated 300.|
|PAN MOCKD1004D|Bureau 500 only. Enter $30,000 for a calculated bank 50.|
|PAN MOCKR1006R|Explicit rejection with explanation.|
|Aadhaar 000000000001|Bureau 746, bank 300.|
|Aadhaar 000000000002|Two cards without stored score. Calculated 300.|

Use one unique fictional document and email per new application. PAN requires five uppercase letters, four digits and one uppercase letter. Aadhaar requires 12 digits. Validation checks format and matches the submitted details. No government or external bureau verification occurs.

## Portal walkthrough

- Overview has the masked virtual card, utilization, credit, upcoming payment, recent merchants and monthly chart. Reveal enables copy. Escape, window blur or 30 seconds remasks the card.
- Credit Profile includes separate scores, assessment date, utilization, repayment history, recommendations, the fallback simulator and decision timeline. The simulator estimates from count and income only.
- Transactions supports filtering, CSV export, disputes and recurring purchases. Simulated disputes move to review after one minute on revisit. No refund or recurring charge is processed.
- Bills & Payments includes simulated repayments, a budget, trends and rewards. Alex starts with $3,260 outstanding. The sample minimum is 5% of cycle purchases less payments, floored at zero. Due date is 14 days after the mock bill starts. Prior months are illustrative and excluded from current balances.
- Card Management includes limits, channels, travel dates, PIN, upgrade, freeze, deactivation and test payments. Simulate a $125 POS purchase on fresh Active Gold to see $16,615 available. International is off by default. Daily limits reset at UTC midnight. Budget alerts start at 80%.
- Settings includes security, privacy and activity. Use the bell and avatar for notifications and profile. No live payment or identity service is connected.

## API handoff

The UI calls src/services/api.js. The default adapter is src/services/mockApi.mjs. bureau.mjs owns fictional records, policy.mjs owns validation and tier decisions, lab.mjs and account.mjs handle account activity. Replace only the adapter where possible. For a future Java gateway serve the frontend over HTTP and set window.API_BASE to a same-origin gateway prefix such as '/api'. Axios sends session cookies. Implement authentication, CSRF protection, authorization, expiration, idempotency, validation, persistence and audit storage server-side. The in-browser mock is not a security boundary. Agree on a secure one-time credential delivery design before any deployment. No Java, database, Kafka or external service is bundled.

Requests and responses use JSON. Use strings for document and card numbers, PINs, OTPs and IDs. Monetary values are USD except explicit integer cents. A successful mutation without a specified result returns {}. Return {message} on errors, 400 for invalid fields, 401 for expired sessions, 403 for access denial and 409 for duplicate requests. The mock throws descriptive errors and dispatches expiry on unauthorized session access.

|Method and path|Body or purpose|Success result|
|---|---|---|
|POST /applications|firstName, middleName optional, lastName, email, mobile, occupation, company and designation for employed/self-employed, income and count numbers, address, postal, documentType, documentNumber|id, username, email, status, events|
|POST /auth/login|username and password, or number and pin|step otp with seconds or step portal|
|POST /auth/verify-otp|code|Password-change stage|
|POST /auth/resend-otp|{}|step otp, seconds|
|POST /auth/change-password|password|Authenticated|
|POST /auth/logout|{}|Session cleared|
|GET /me/portal|Authenticated customer only|id, firstName, status, score, documentType, credit, eligible, decision, card, events and account views|
|GET /applications/{id}/history|Current assessment snapshot|score, credit|
|POST /applications/{id}/assessment|Idempotent read of the assessment triggered at submission|score, credit|
|GET /applications/{id}/status|Owner only|id, status, reason|
|GET /applications/{id}/eligible|Owner only|mode, offers, cards, preferred, recommendations, status, reason|
|POST /applications/{id}/identity|documentType, documentNumber|matches boolean|
|POST /applications/{id}/card|tier, confirmed true|Refresh portal for generated card|
|POST /cards/{id}/pin|number, current, documentType, documentNumber, pin, confirm|Activates or changes PIN|
|GET /applications/{id}/audit|Owner only|Event array|

Application states are Submitted, Under verification, Credit assessment completed, then Eligible, Additional documents required or Rejected. Card selected and Card generated occur within the same confirmed request. Activated follows successful PIN setup. The event history preserves intermediate states. The OTP verifies the simulated email only.

- credit includes source, assessedAt, bureauScore, declared, usedCount, matched, income, utilization, limit, outstanding and cards with issuer, last4, status, limit, outstanding, onTime, late and missed. The numeric top-level score is the bank score. The service records the assessment by document in memory.
- decision.cards includes tier, allowed, reason, limit and benefits. eligible and decision.offers contain allowed tier names only. Recommendations map interests to allowed tiers or null. A card includes id, number, tier, limit, active, disabled, frozen, online, international, pending and temporary until activation. Never expose a permanent PIN.
- Audit events include id, reference, action, timestamp (ISO), result, at (milliseconds), title and journey flag. The timeline uses application events. Settings → Activity lists all events. No secret values or full identity numbers belong in the audit.
- Mock-only demo login uses POST /auth/demo with scenario. The simulated email viewer is local to the test session. Do not implement demo shortcuts in a production gateway.

|Additional route|Contract|
|---|---|
|GET /cards/{id}/transactions|Array of [category, USD amount, {id, at, channel, merchant, status, recurring}]. Portal history holds comparison months.|
|PATCH /cards/{id}/settings|{frozen}, {disabled:true} or {limit, online, international}|
|PATCH /cards/{id}/controls|{daily, single} whole dollars|
|POST /cards/{id}/upgrade|{}|
|POST /cards/{id}/payments|{id, cents} with unique request ID|
|POST /cards/{id}/simulate|{channel, category, cents, recurring} returns approved with id or reason|
|POST /cards/{id}/preferences|{budget}, {consent}, {start,end} or {pos,contactless}|
|POST /cards/{id}/disputes|{id} for a purchase|
|PATCH /me/notifications|{id} or {} for all|
|PATCH /me/profile|{email, mobile} updates login email|

The portal also returns profile, alerts, bill, controls, prefs, cases, daily, travel and history. See account.mjs and lab.mjs for fixture schemas.

## Build and verification

Node 22 and Microsoft Edge were used. From the extracted directory run npm ci, npm run build, npm test, then npm run test:browser. The browser suite uses playwright-core and installed Edge. It opens the local bundle. Use fictional data only.

- test.mjs, mail.test.mjs and lab.test.mjs exercise boundaries, assessment storage, exact and extended policies, auth stages, invalid inputs, issuance, audit safety, payments and card controls.
- journey.cjs covers Aadhaar, masked review, OTP failure, expiry, session recovery, scenarios, exact policy and duplicate prevention.
- smoke.cjs covers PAN, first login, activation, card login, payments, controls, filters and notifications.
- demo.cjs, layout.cjs and portal.cjs cover simulated failures, rewards, security, dark mode, keyboard operation, responsive layouts and browser console checks.


