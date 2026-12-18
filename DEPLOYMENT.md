# Student Portal deployment

The repository root contains frontend/, backend/, and Dockerfile.
Use this root as Render's build context; do not set the root to backend/.

## Render settings

- Service type: Web Service
- Runtime: Docker
- Dockerfile path: ./Dockerfile
- Plan: Free
- Health check path: /healthz
- Environment variable SPRING_PROFILES_ACTIVE: prod
- DB_URL: jdbc:mysql://YOUR_TIDB_HOST:4000/mydb?sslMode=VERIFY_IDENTITY
- DB_USERNAME: the complete TiDB username, including its prefix
- DB_PASSWORD: the current TiDB password

Do not commit credentials. Render builds React and packages its output into
the Spring Boot JAR. Both the UI and API use the generated HTTPS domain.
Do not configure REACT_APP_API_URL for this same-origin deployment.

## Database prerequisites

For a new empty database only, import the structure-only SQL export. Do not
re-import a full schema dump over the existing live mydb database.
The production profile validates rather than modifies the schema.
Tables must include admission_documents.uploaded_at and the unique key on
(application_id, document_type). Allow the deployed service's connections in
TiDB's network access settings; the desktop IP allowance alone does not allow
the deployed service. Restrict access to the service's documented outbound
addresses where supported.

Apply database/002_automated_review.sql and database/003_retire_teacher_role.sql
first in student_portal_test; use a separately reviewed production database
selection during deployment. Production copies explicitly targeting mydb are
in database/production/: apply 002 then 003 only after checking existing
columns/tables and backing up the live database. Migration 003 disables former teacher accounts
without deleting admission records. No teacher account is created or supported.
Only STUDENT and PRIVACY_ADMIN may log in; privacy administration cannot approve
or reject admission applications. Retired manual-review APIs are denied.

## Local development

Run the frontend with npm ci followed by npm start from frontend/.
Follow AUTOMATED_REVIEW.md to install local OCR. In a separate PowerShell
terminal at the repository root, set DB_URL, DB_USERNAME and DB_PASSWORD
privately for student_portal_test, then run:

    .\scripts\start-automated-review.ps1

Both automated review and deterministic decisions must remain enabled; there
is no manual fallback. Configure OCR paths/language packs and admission policy
explicitly in production, and benchmark the container before deployment.

Only production uses secure HTTPS session cookies. The default and cloudtest
profiles support local HTTP. Development React defaults to localhost:3304;
production React uses the same origin as the page.

## Build and verification

With Docker installed, build from this root:

    docker build -t student-portal .

The image builds with Node 22 and Java 21. Maven packaging in the Dockerfile
skips test execution because the existing context test needs a database;
perform the live checks below separately.

After deployment verify /healthz and direct visits/refreshes to /login,
/profile, /privacy-centre and /privacy-admin (with appropriate accounts). Check
student registration/login, both document uploads, automated decisions, correction
and resubmission. Old /teacher-review and /admissions/review/** URLs must be
blocked, including for a former teacher session. Test non-owner access denial
and privacy administrator access separately. Old /student CRUD
endpoints are denied in production; admissions endpoints retain role checks
and CSRF protection. A free Render instance may sleep and restart; in-memory
login sessions are lost on restart. Documents and accounts persist in TiDB.

No cloud deployment has been performed by preparing these files.
## OCR container configuration

The runtime installs Python, Tesseract English, Pillow and PDFium, then switches
 to a non-root user. Build-time smoke checks verify OCR imports, executable access
and a readable application JAR. No database credentials are embedded in the image.
Fictional sample uploads are excluded from the Docker build context.

Required production settings (values are selected policy, not credentials):

| Setting | Value |
|---|---|
| SPRING_PROFILES_ACTIVE | prod |
| ADMISSION_REVIEW_ENABLED | true |
| ADMISSION_AUTO_APPROVE | true |
| ADMISSION_MINIMUM_TENTH | 50 for the tested demo policy |
| ADMISSION_MINIMUM_QUALIFYING | 50 for the tested demo policy |
| ADMISSION_POLICY_VERSION | demo-50-v1 for the tested demo policy |
| OCR_PYTHON | /opt/ocr/venv/bin/python (image default) |
| OCR_SCRIPT | /opt/ocr/reviewer.py (image default) |
| TESSERACT_CMD | /usr/bin/tesseract (image default) |
| OCR_LANGUAGES | eng (image default) |
| OCR_TIMEOUT_SECONDS | 45 per page (image default; allowed range 5–60 seconds) |
| OMP_THREAD_LIMIT | 1 (image default) |

Do not carry Windows OCR paths or the outage-test stub into Render environment
settings. Do not override the image paths unless deploying a compatible worker.
Keep current production DB credentials private and DB_URL targeting mydb, not
the test schema. Render supplies PORT; the app listens on 0.0.0.0. No teacher flag
is required or supported. Confirm the institution's rules before real admissions;
the tested 50-percent thresholds are explicitly demo rules.

Docker is unavailable locally. The baseline image built successfully on Render
and its non-root import/executable checks passed. The separate test service
started after DB_URL was corrected to student_portal_test, but real uploaded
fixtures returned UNAVAILABLE. Full PDF/PNG OCR build checks and safe failure
codes are now added; the updated container still needs online verification.
No production migrations or changes to the original live service were made.
Benchmark OCR memory/latency on the target instance with fictional files before
real uploads; the free configuration has not been capacity-tested.

## OCR failure diagnostics

The test service reported OCR_TIMEOUT with the previous 15-second page limit.
The image now allows 45 seconds per page and limits Tesseract to one thread.
The Java worker still enforces its 80-second total limit, including multi-page
documents. Timeouts leave the application without a final admission decision;
eligibility and document confidence checks remain unchanged. Verify this change
with an upload on the test service after deployment.

Filter runtime logs for `Memo reader unavailable:`. Only fixed codes are logged;
never raw exception messages, OCR text, document bytes, commands or credentials.

| Code | Interpretation |
|---|---|
| OCR_TIMEOUT / WORKER_TIMEOUT | Processing exceeded the configured hard limit |
| OCR_EXECUTABLE_MISSING / OCR_DEPENDENCY_MISSING | Reader installation/configuration issue |
| OCR_PROCESS_KILLED / WORKER_EXIT_137 | A process was killed; inspect instance resource events before attributing a cause |
| OCR_PROCESS_FAILED / OCR_IO_FAILURE | OCR process or OS operation failed |
| WORKER_START_FAILURE_OS_12 | OS could not allocate resources to start the worker |
| WORKER_IO_OR_OUTPUT_FAILURE / WORKER_OUTPUT_INVALID | Bridge I/O or JSON contract failure |
| WORKER_BUSY | Another OCR request is using the single reader slot |

The Docker build runs ocr/smoke_test.py as the runtime user using generated
fictional PNG and PDF memos. Passing this build test does not prove that the free
runtime instance has enough CPU/RAM for uploads; repeat real-request tests online.
Do not bypass classification/eligibility checks to resolve an infrastructure error.
