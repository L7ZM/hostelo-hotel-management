# Optional deployment on Render and Neon

The public demo runs on Wispbyte. This guide covers the alternative Render Docker setup. Spring Boot serves Angular and the API over the same origin. Neon stores the fictional catalog, reservations, and invoices in PostgreSQL.

## Local verification

Run Angular unit tests and build the hosting target from front/angular.

    npm ci
    npm run test:ci
    npm run build -- --configuration production,hosting

With Docker available, build the same image that Render will build from the repository root.

    docker build -t hostelo-demo .

Use a fresh disposable PostgreSQL database to run locally. Supply the six secrets listed below through an untracked environment file or your shell. Bind the test container to loopback.

    docker run --rm --env-file .env.demo -e DEMO_SEED_ENABLED=true -p 127.0.0.1:10000:10000 hostelo-demo

Verify [readiness](http://127.0.0.1:10000/healthz) and open the [demo](http://127.0.0.1:10000/). A successful readiness response means the application has finished startup and can query PostgreSQL. Compile the normal production target without the hosting override to keep using demo.ps1 and the separate local API.

## When publication is approved

1. Confirm redistribution rights for the bundled hotel photos and logo or replace them with cleared assets. Use a fresh Neon project dedicated to the fictional demo. Review what will enter the Git provider, including repository history. Keep connection strings, demo credentials and database exports out of Git.
2. Create the Neon PostgreSQL database. Copy the direct host, database, role and password from Neon Connect. The direct endpoint works for the initial schema update and the app uses a small JDBC connection pool.
3. Use the root render.yaml with the approved branch after pushing is authorized. The Blueprint includes one Docker web service on the Free plan, manual deploys, and a health check at /healthz. No Render database is provisioned.
4. Set these dashboard environment values.

| Value | Source |
| --- | --- |
| DB_URL | JDBC URL of the form `jdbc:postgresql://<direct-neon-host>/<database>?sslmode=verify-full` |
| DB_USERNAME | Neon database role |
| DB_PASSWORD | Password for that Neon role |
| JWT_SECRET | Fresh Base64-encoded value of at least 32 random bytes. Generate it with `openssl rand -base64 32` or PowerShell `[Convert]::ToBase64String([Security.Cryptography.RandomNumberGenerator]::GetBytes(32))`. |
| DEMO_ADMIN_PASSWORD | Private staff demo password, 12–72 characters and at most 72 UTF-8 bytes |
| DEMO_GUEST_PASSWORD | Separate guest demo password with the same length requirements |

5. Start the service, verify /healthz and refresh /book and /ManageBooking directly. Use guest-demo@example.invalid for the guest walkthrough and staff@example.invalid for staff checks. Keep the staff password private. Share the demo URL and guest access only with the intended reviewers.

The seed runs once against an empty database and commits atomically. It adds three rooms with photos, four fictional accounts, three extras, and a pending, a paid, and an unpaid reservation. Relative stay dates are computed on first boot. Restarts preserve bookings and edits. Changing seed passwords in the dashboard does not reset existing accounts. Use the app password change form to rotate them. When seeding is enabled against a nonempty database without the seed marker, startup fails without granting a role to any existing account.

Render Free can sleep after inactivity and Neon has free usage limits. The first visit can take longer while services wake. This deployment is for portfolio traffic and fictional data. Payment status records offline payment, and the app does not collect payment information. Real hotel use would require managed migrations, backup and restoration procedures, abuse controls, and billing and cancellation records.

[Render Blueprint reference](https://render.com/docs/blueprint-spec) · [Render free hosting limits](https://render.com/docs/free) · [Neon secure connections](https://neon.com/docs/connect/connect-securely)

For the seeded, read-only browser smoke test, run `node checks/hosted.mjs` from front/angular with HOSTELO_HOSTED_URL, HOSTELO_TEST_PASSWORD, and HOSTELO_TEST_GUEST_PASSWORD set in the shell. The check uses installed Chrome and verifies same-origin requests, deep links, demo sign-in, room photos, staff PDF download and the guest invoice without editing demo records.

The write-enabled browser suite can also run against a disposable local hosting instance. Set HOSTELO_E2E_BASE_URL to its loopback URL, set HOSTELO_TEST_PASSWORD, then run `npm run test:browser` from front/angular. It exercises registration, availability, booking, staff confirmation, payment status, PDF download, room and customer changes, cancellation, and profile and password updates.

## Manual Free web service

If the Blueprint flow is unavailable, open Render's New Web Service form and select Public Git Repository. Use https://github.com/L7ZM/hostelo-hotel-management, branch main, Docker runtime, Frankfurt, and the Free instance. Set the health-check path to /healthz and disable automatic deploys if available. For the manual service you can set NEON_DATABASE_URL to the complete PostgreSQL connection string from Neon in place of the three DB_* settings. The entrypoint converts it to a JDBC URL and requires certificate and hostname verification. Set JWT_SECRET, DEMO_ADMIN_PASSWORD, DEMO_GUEST_PASSWORD and DEMO_SEED_ENABLED=true as described above. Paste the database URL straight into Render's environment settings. Keep it out of chat, screenshots and Git.
