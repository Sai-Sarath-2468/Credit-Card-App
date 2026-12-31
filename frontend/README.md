# Grove frontend

The default build connects to the local Spring Boot backend. Use fictional customer details only.

## Full backend demo

Start `backend/run-demo.ps1` in one PowerShell window. In another, run:

```powershell
Set-Location frontend
npm start
```

Open `http://localhost:4173`. The backend creates the account and application, calculates and stores its rating, records acceptance of the exact offered card, issues the synthetic card, reveals its temporary activation PIN once to its authenticated owner, and activates it after password re-verification. Active cards can be blocked or have online purchases toggled.

The demo persists customer, application, rating and card data in H2 under `backend/.local-demo`. An unviewed temporary PIN is held in memory and is lost if Spring Boot restarts. Delete `.local-demo` to reset the demo.

## Offline prototype

The separate in-browser simulation remains available by setting `window.API_BASE` to an empty string in `config.js`. It uses fictional in-browser data; the default configuration uses the backend.
