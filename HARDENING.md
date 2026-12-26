# Hostelo engineering notes

The original Git baseline is 0d4d1b5. This work used the supplied audit summary, source inspection, a disposable PostgreSQL 16 cluster and Chrome. The separate original Markdown audit was unavailable. The original Spring and Angular monolith and Git history remain intact.

## What was verified locally

| Check | Result and scope |
| --- | --- |
| PowerShell demo launcher, TestOnly mode | Maven clean package passed 28 tests, zero failures, errors or skips. Java 21, PostgreSQL 16. |
| npm ci with scripts disabled | Clean installation from the lockfile. |
| npm run build | Production build passed. Initial Angular bundles total 452.93 kB, below the original 500 kB warning. This excludes separately loaded assets and a 1.10 MB lazy module. |
| npm run test:ci | 30 passing Chrome Headless tests. Many are component creation checks. Other cases test route visibility, dates, pricing and authentication headers. |
| npm audit | Zero reported findings including development dependencies on the checked lockfile. Overrides in package.json need periodic review as Angular tooling updates. |
| OSV querybatch | 110 Maven runtime coordinates queried, 110 results, zero matches at scan time. This excludes build plugins and vendored assets. |
| BrowserTest mode | Separate guest and staff sessions on the built app. Registration, login, room search, extras, booking, confirmation, invoice PDF, service and customer CRUD, room edit retaining photos, cancellation, profile update and protected navigation. Desktop 1280 × 800 and selected mobile screens at 390 × 844. |

Follow the [README](README.md) to repeat the checks. The Windows launcher supplies the database and environment for the tests. Direct Maven runs require the same setup. The browser script is [checks/browser.mjs](front/angular/checks/browser.mjs). The browser workflow uses a fresh dataset with three rooms and one parking service. It never calls a live hotel.

## Security review

Paths below are relative to Back/src/main/java/com/udev/hotel or front/angular/src/app. Findings describe code and local test results. They are not a security certification.

| Priority | Finding and impact | Fix and verification |
| --- | --- | --- |
| P0 · S01 | Committed database and signing values could enable unauthorized access if reused. | Back/src/main/resources/application.properties now uses environment variables. JwtService rejects short keys. The owner must rotate any deployed historical credentials. |
| P0 · S02 | The old public room wildcard included writes. Method annotations were inactive. | config/SecurityConfig.java lines 19–48 enables secured methods, limits anonymous access to guest reads and authentication, restricts administration and rejects unmatched requests. AccessPolicyTest checks both allowed and denied calls. |
| P0 · S03 | A customer could target someone else’s reservation or invoice. | service/ReservationService.java checks the principal before any reversal. service/FactureService.java line 46 scopes invoice reads by owner. The legacy admin cancellation path ignores its username parameter. OwnershipTest and BookingFlowTest cover cross-account rejection. |
| P0 · S04 | The frontend could send a bearer token to an unrelated destination. The old JWT subject could also survive email reuse. | services/interceptor/http-interceptor.service.ts lines 20–34 restrict automatic attachment to the configured local API. service/JwtService.java lines 20–55 verifies issuer, signature, expiry, user ID and credential version. A password change replaces the version. JwtServiceTest and the password-change integration test cover invalidation. |
| P0 · S05 | Password fields, account logs and unfiltered exception text could expose sensitive data. | User and UserDTO use write-only passwords. Signup returns only an ID. Account logging was reduced. Expected validation, authorization and conflict errors have safe responses. UserTest checks JSON and string output. |
| P1 · S06 | Upload names and MIME headers are client-controlled. The obsolete file reader used disk paths while uploads lived in PostgreSQL. | service/RoomPhotos.java accepts up to six JPEG or PNG images, checks dimensions before decoding and re-encodes the result. Multipart limits are 5 MB per file and 10 MB per request. RoomPhotosTest rejects mislabeled bytes. The unused disk read route was removed. |
| P1 · S07 | Legacy packages had known advisories. | Migrated to Spring Boot 4.2.1, Spring Security 7.2.1, Java JWT 4.6.2, Angular 20 and PrimeNG 20. Dropped unused editor packages and scripts. The launcher and browser tests verify compatibility of these specific builds. |

## Functional decisions worth discussing

### Why can two valid requests create an invalid booking?

A query and an insert are separate operations. Two requests can both read “available” before either writes. ReservationService.createReservation now locks the room row in the same transaction as the overlap check and insert. The next writer waits and then sees the committed booking. BookingFlowTest starts two worker threads together and asserts one success, one conflict and one persisted reservation. This assumes all writers follow the service protocol. Direct SQL writers would need a database constraint.

### Why is checkout exclusive?

Search and creation now use the same overlap rule. A stay overlaps if its start is before the requested end and its end is after the requested start. A stay ending on May 9 can be followed by another arriving May 9. RoomBookingComponent sends local calendar dates without converting midnight to UTC. Both layers reject reversed and zero-night stays. Maintenance rooms are excluded.

### How do pricing and loyalty stay consistent?

FactureService.quote uses decimal arithmetic for nightly room and extra rates and rounds once to cents. Two nights at 390 MAD plus 50 MAD nightly parking cost 880 MAD. Fifty points buy a half-price stay. The server checks the opening balance and stores the quoted total. BookingFlowTest changes the room price before confirmation and verifies that the invoice still shows the earlier amount.

The inherited cancellation code overwrote the five-point penalty. The implemented policy awards 10 points on booking, reverses the award on cancellation, returns 50 redeemed points and deducts five extra points for cancellation fewer than two calendar days before arrival. Balances floor at zero. The test suite covers 50 opening points, a discounted quote of 62.63 MAD for a 125.25 MAD night and a late cancellation leaving 45 points. These are portfolio assumptions. Confirm them with a hotel before real use. Earning at booking time permits reward farming and should change to earning after completed stays for real rewards.

### What did a real browser find that mocks missed?

The room query returned a misleading 401 when PostgreSQL attempted to read a large photo outside a transaction. ChambreService now reads available rooms in a read-only transaction, and error dispatches can reach Spring’s error handling. A regression test deliberately avoids an outer test transaction. The browser also exposed styling that only initialized on eager routes. HotelModule now configures the theme when the module loads.

### What changed in the UI?

Guest routes use a responsive header, keyboard-accessible controls, date search, consistent MAD pricing and explicit loading and empty states. The old contact form never submitted and the landing page advertised expired offers. Guest help and a local photo tour replace those misleading screens. Admin confirmation creates a real PDF via InvoicePdf because the former Jasper template was missing. The staff room editor keeps photos when no replacements are selected.

### What would you say in an interview?

Start with a bug you can reproduce. For example, show the competing-bookings test, explain the transaction boundary, then demonstrate a back-to-back stay. Distinguish the original team project, changes assisted by Codex and code you personally reviewed and can explain. Do not claim individual authorship of the whole project.

## Remaining release checklist

- [x] Isolated local demo, automated backend and frontend checks, verified screenshots and real browser workflow.
- [x] Local dependency metadata checks and a CI workflow definition.
- [ ] Review the changes with Houssam and confirm original collaborator attribution, historical secret rotation and third-party asset rights before publishing.
- [ ] Run GitHub Actions after approval. No remote run or push was made.
- [ ] Before public exposure, add versioned migrations, TLS, rate limiting, deployment origin configuration, hardened session storage and backup procedures. Current tab storage is JavaScript-readable. Logout clears the browser copy, while a copied token can remain valid until expiry or a password change.
- [ ] For production billing, preserve payment history and use a formal cancellation/refund ledger. The demo deletes cancelled records and linked invoices and does not accept payments.
- [ ] Broaden accessibility, cross-browser and load testing. Only selected mobile screens were checked. A full penetration test was outside this local review.
- [ ] Container deployment and a public demo remain separate work. AI search was deferred because date and type filters cover the current three-room catalog.
