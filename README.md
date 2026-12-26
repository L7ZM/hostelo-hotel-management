# Hostelo Portfolio Demo

Hostelo is a fictional boutique hotel booking and operations app built with Angular, Spring Boot, and PostgreSQL. It began as the [Hostelo team project](https://github.com/L7ZM/Hostelo). This edition documents the AI-assisted redesign and the engineering changes that support it.

## Try the demo

[Open the live Hostelo demo](https://autopilot-pawing-transform.ngrok-free.dev/)

The demo runs on Wispbyte Free with a dedicated Neon PostgreSQL database. Its assigned ngrok HTTPS address stays the same after a restart. On a first visit, ngrok may show a **Visit Site** screen. Use fictional details when creating a guest account. Confirmations, invoices, and payment status are simulated. Staff credentials are issued privately.

### Guest walkthrough

1. Open **Rooms** and choose check-in and check-out dates.
2. Set the guest count, search, and use filters or open a room's details.
3. Choose **Review stay**, sign in, select any extras, and confirm the booking.
4. Open **My bookings**. A new request appears as **Pending**. After staff confirmation, **View invoice** displays the price breakdown and payment status.

### Staff walkthrough

Sign in with the private staff account and open **Reservations**. Confirm a pending request to issue its invoice. Use **Mark paid** to record a simulated offline payment and **Download invoice** to export the PDF. The staff navigation also provides room, customer, and service management.

## Before and after

The [visual comparison](docs/before-after.svg) shows the earlier local baseline and the current redesign. It is an annotated illustration, not a screenshot. This keeps the comparison independent of the original photographs.

| Area | Before | After |
| --- | --- | --- |
| Guest browsing | Full-bleed hero and basic room search | Editorial layout, responsive photos, date validation, capacity and amenity filters, room previews |
| Booking | Brief selection summary | Nightly rates, extras, loyalty discount, and a mobile confirmation button that stays reachable while scrolling |
| Staff work | Reservation list and basic invoice workflow | Responsive action groups, distinct confirmation dialogs, recorded payment status, PDF download |
| Accounts | Profile edits interrupted the session | Personal details save without logout. Password changes invalidate sessions |
| Hosting | Separate local frontend and API | One same-origin service, a PostgreSQL readiness check, and fictional data seeded on first startup |

[What changed and how it was verified](docs/deploy-demo.md)

## Architecture

| Layer | Responsibility |
| --- | --- |
| Angular and TypeScript | Guest room search and booking, profile, invoices, and staff operations. The hosting build calls Spring Boot on the same origin. |
| Spring Boot and Spring Security | REST API, session authentication, guest and staff authorization, reservation validation, and invoice generation. |
| PostgreSQL on Neon | Rooms, users, availability, extras, reservations, invoices, and payment state. The Java client verifies both the certificate and hostname. |
| Wispbyte | Runs the packaged application on Java 21. Spring Boot serves the compiled Angular app and API from the same JAR. |

The guest submits a pending reservation. A staff member confirms it, which issues an invoice. Confirmation and payment are separate actions. Staff can record payment and download the PDF. Guests can see invoice details for their own reservations.

## Engineering decisions

- **Keep account changes predictable.** Profile edits update the account while the session stays active. A password change invalidates sessions so old sign-ins cannot continue using the account.
- **Enforce permissions in the API.** Staff actions require a staff role. Guest reservation and invoice requests are checked against the authenticated account.
- **Validate bookings on the server.** The calendar gives immediate feedback, while the API validates dates and protects against conflicting reservations even when clients submit concurrently.
- **Keep the deployable demo self-contained.** The hosting build serves Angular and Spring Boot from one origin. The readiness check at `/healthz` verifies a real database query before the service is considered available.
- **Make the redesign usable at narrow widths.** The booking and staff views preserve readable labels, reachable actions, and room image space on small screens. Local images use responsive formats and below-the-fold loading.

### Live verification

On December 26, 2026, the HTTPS deployment passed a date-based availability search, fictional guest registration and sign-in, reservation submission, and staff confirmation in the browser. The guest could retrieve the issued invoice, and the staff PDF opened in Chrome. The invoice remained unpaid after confirmation, as expected. These checks used fictional data only.

## Run locally

Requirements are Node.js 22, Java 21, Maven 3.9, PostgreSQL 16, Python 3, and PowerShell 7 for the Windows demo launcher. Chrome is used for the browser suite.

```powershell
cd front/angular
npm ci
npm run test:ci
npm run build
cd ../..
./demo.ps1 -TestOnly
./demo.ps1
```

Choose a temporary staff password when prompted. Open [the local app](http://localhost:4200/) and use **staff@example.invalid** for staff access. Register a fictional guest in a second browser session. The launcher uses a disposable PostgreSQL database. Use `./demo.ps1 -BrowserTest` on a fresh instance to run the automated guest and staff flow.

## Deployment

The live demo uses the [Wispbyte launcher](start-hostelo.sh). It downloads the release JAR on first start, checks its SHA-256 digest, reads deployment secrets from the server environment file, and starts the app with a constrained Java heap. Keep the database connection string, JWT secret, and seed passwords in the hosting dashboard. Use the dedicated demo database so the seed cannot affect real property data.

For the free HTTPS endpoint, the launcher reads `NGROK_AUTHTOKEN` from the private Wispbyte environment file and `HOSTELO_NGROK_URL` from the startup configuration. Set the URL to the development domain assigned to your ngrok account. The agent reconnects to that address after Wispbyte restarts and forwards traffic to Hostelo on loopback. Wait for `/healthz` to return HTTP 200 before starting a walkthrough. The address stays assigned to the account, while availability still depends on Wispbyte, Neon, ngrok quotas, and the free host's periodic login requirement.

The repository also includes a Docker build and an optional Render Blueprint. The [deployment guide](docs/deploy-demo.md) covers that configuration, database settings, seed behavior, and local and hosted browser checks.

## Repository guide

| Path | Contents |
| --- | --- |
| [front/angular](front/angular) | Angular app, unit tests, and browser checks |
| [Back](Back) | Spring Boot API, persistence, and backend tests |
| [docs](docs) | Deployment, before-and-after illustration, and media credits |
| [HARDENING.md](HARDENING.md) | Security and reliability changes from the original review |

## Credits and scope

The original team retains credit for the [upstream Hostelo project](https://github.com/L7ZM/Hostelo). This separate snapshot has no upstream Git history, inherited binaries, original project photographs, or original logo. The fictional hotel images were generated for this edition. See [media and font credits](docs/media-credits.md). Publication permission covers this repository and demo. No general software redistribution license is asserted here.

Hostelo is a portfolio demonstration. It does not collect card information or connect to a real property. Use invented guest details and test reservations only.
