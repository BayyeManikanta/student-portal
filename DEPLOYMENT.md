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

Do not carry Windows OCR paths or the outage-test stub into Render environment
settings. Do not override the image paths unless deploying a compatible worker.
Keep current production DB credentials private and DB_URL targeting mydb, not
the test schema. Render supplies PORT; the app listens on 0.0.0.0. No teacher flag
is required or supported. Confirm the institution's rules before real admissions;
the tested 50-percent thresholds are explicitly demo rules.

Docker was not found in PATH or its standard Windows installation path during
this readiness check. The Docker build and non-root smoke checks have not run.
A successful React build and Java compilation do not establish container success.
No production migrations, pushes or deployment were performed in this check.
Benchmark OCR memory/latency on the target instance with fictional files before
real uploads; the free configuration has not been capacity-tested.
