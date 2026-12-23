# KaamConnect — *Every Work. The Right Worker.*

A full-stack **Java 21 + Spring Boot 3.5 + Spring Security 6 + Spring Data JPA + Thymeleaf + Bootstrap 5 + MySQL 8** worker hiring and service booking platform built for fair Indian market pricing, worker incentives, and post-booking end-to-end encryption.

---

## Key Features

### 1. Reasonable India-Market Rate Card (15 Categories)
| Service / Worker | Estimated Hourly Rate | Standard Billing Method |
|---|---|---|
| Plumber | ₹200 – ₹400 / hr | Usually charged per visit/job (₹200–₹500 for minor leaks or tap fixes) |
| Electrician | ₹200 – ₹400 / hr | Charged per point/task (₹150–₹350 for switches, fans, or minor wiring) |
| House Painter | ₹100 – ₹175 / hr | Typically billed per sq. ft. (₹12–₹35/sq. ft. with material) or daily wage (₹800–₹1,400/day) |
| AC Technician | ₹300 – ₹600 / hr | Charged per service/task (₹315–₹625 for inspection or foam-jet cleaning; gas refills extra) |
| Vehicle Mechanic | ₹200 – ₹500 / hr | Billed per job/service (₹250–₹500 for two-wheeler labour; ₹500–₹1,500+ for cars) |
| Construction Worker | ₹75 – ₹150 / hr | Strictly billed as a daily shift (₹600–₹800/day helpers; ₹900–₹1,200/day masons) |
| House Cleaning | ₹150 – ₹300 / hr | Billed per session/room or full-home deep cleaning (₹1,500–₹4,000+ per home) |
| Driver | ₹150 – ₹250 / hr | Minimum 2-to-4-hour booking slab (₹300–₹500 for first 2–4 hours) |
| Gardener | ₹100 – ₹200 / hr | Half-day/full-day basis (₹600–₹1,000/day) or monthly visits |
| Computer Technician | ₹250 – ₹500 / hr | Per visit/diagnosis (₹300–₹600 for software/OS fixes; hardware parts extra) |
| Carpenter, Cook, Tailor, Appliance Repair, Other Services | ₹150 – ₹500 / hr | Transparent upfront quote or standard per-job rate |

### 2. First-Time Customer Offer — 30% OFF
- Automatically calculated server-side in `PricingService` for any customer's **first non-cancelled booking**.
- Live JavaScript preview updates as hours change.
- **Worker-fair design**: KaamConnect absorbs the 30% welcome discount — `workerPayout` always equals the full subtotal so workers are never underpaid.

### 3. Automatic Worker Milestone Incentives — ₹500 Every 5 Completed Jobs
- Whenever a customer (or admin) confirms a booking as `COMPLETED`, `BookingService` increments the worker's completed job count and checks `completedCount % 5 == 0`.
- Automatically inserts a unique `worker_incentives` ledger entry (`₹500.00 CREDITED`), updates total incentives earned, and sends a notification.
- Worker Dashboard and Earnings pages display a live **x / 5 progress bar**.

### 4. End-to-End Encryption (E2EE) After Booking
Implemented in `com.kaamconnect.crypto.BookingCryptoService`:
- **Per-booking key derivation**: HKDF-SHA256 (RFC 5869) derives a unique 256-bit AES key per booking using `KAAMCONNECT_MASTER_KEY`, salt (`kc-salt:<bookingCode>`), and participant binding (`customerId:workerUserId`).
- **Authenticated encryption**: `AES/GCM/NoPadding` with a fresh 96-bit `SecureRandom` IV and 128-bit GCM auth tag.
- **AAD binding**: Each field (`service_address`, `work_description`, `message`) is cryptographically bound to `(bookingCode, customerId, workerUserId, fieldName, keyVersion)` — preventing tampering or cross-booking replay attacks.
- **Safety fingerprint**: Every booking gets a human-verifiable code (`KC-XXXX-XXXX-XXXX`) plus a browser-side WebCrypto integrity verification button (`e2ee-verify.js`).
- **Database confidentiality**: Addresses, descriptions, and chat messages are stored in MySQL strictly as `enc:v1:<iv>:<ciphertext>` envelopes.

### 5. Role-Based Security
- Three roles: `CUSTOMER`, `WORKER`, `ADMIN`.
- BCrypt password hashing, Spring Security 6 RBAC, CSRF protection on every form, session fixation protection, magic-byte image upload validation (JPG/PNG/WebP, max 2 MB, UUID filenames).
- Strict ownership checks prevent customers or workers from reading or modifying unauthorized bookings.
- Overlap protection prevents double-booking the same worker in overlapping time slots.

---

## Demo Accounts (auto-seeded on first run)

| Role | Email | Password | Notes |
|---|---|---|---|
| Admin | `admin@kaamconnect.in` | `Admin@123` | Verify workers, manage categories/complaints/payments |
| Customer (New!) | `arjun@demo.in` | `Customer@123` | Eligible for **30% OFF** first booking |
| Customer (Returning) | `priya@demo.in` | `Customer@123` | Has completed + active encrypted bookings |
| Worker (Plumber) | `ramesh@demo.in` | `Worker@123` | Verified, 5 jobs completed, ₹500 incentive unlocked |
| Worker (AC Tech) | `imran@demo.in` | `Worker@123` | Verified, 10 jobs completed, ₹1,000 incentives unlocked |

---

## Running Locally

### Option A: With MySQL 8 (Default)
1. Ensure MySQL 8 is running and execute `database/schema.sql` (or let Hibernate auto-create the database).
2. Configure environment variables or update `src/main/resources/application.properties`:
   ```bash
   export DB_URL="jdbc:mysql://localhost:3306/kaamconnect?createDatabaseIfNotExist=true&useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=Asia/Kolkata"
   export DB_USERNAME=root
   export DB_PASSWORD=your_password
   export KAAMCONNECT_MASTER_KEY=$(openssl rand -base64 32)
   ```
3. Run:
   ```bash
   mvn spring-boot:run
   ```

### Option B: Zero-Setup Local Demo (H2 MySQL-Compatibility Mode)
```bash
mvn spring-boot:run -Dspring-boot.run.profiles=local
```
Open `http://localhost:8080`. (H2 console available at `/h2-console`.)

### Run Unit Tests
```bash
mvn test
```

---

## Deploying to Render

This repository includes a production multi-stage **`Dockerfile`** (Maven + Eclipse Temurin 21 JRE Alpine) and a **`render.yaml`** Blueprint.

1. Push this project to a GitHub/GitLab repository.
2. On [Render](https://render.com), click **New → Blueprint** and connect your repository. Render reads `render.yaml` automatically.
3. Configure your managed **MySQL 8** database (e.g., Aiven for MySQL free tier, Railway, TiDB Serverless, or AWS RDS) and set these environment variables in Render Dashboard:
   - `DB_URL` — `jdbc:mysql://<host>:<port>/<db>?sslMode=REQUIRED&serverTimezone=Asia/Kolkata`
   - `DB_USERNAME` — database username
   - `DB_PASSWORD` — database password
   - `KAAMCONNECT_MASTER_KEY` — auto-generated by Render (or supply `openssl rand -base64 32`)
   - `SPRING_PROFILES_ACTIVE` — `prod`
4. Render automatically builds the Docker image, runs `/actuator/health` health checks, and exposes your live HTTPS URL.

> **Note:** If `DB_URL` is left unset during an initial preview deploy, `application-prod.properties` falls back to embedded MySQL-mode H2 storage inside `/app/data` so the container starts cleanly for demos. Always connect a managed MySQL 8 database for persistent production data.
