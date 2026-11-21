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

Import the structure-only SQL export into the empty hosted mydb database.
The production profile validates rather than modifies the schema.
Tables must include admission_documents.uploaded_at and the unique key on
(application_id, document_type). Allow the deployed service's connections in
TiDB's network access settings; the desktop IP allowance alone does not allow
the deployed service. Restrict access to the service's documented outbound
addresses where supported.

The schema export contains no accounts. Register a new account and, using an
authorized database connection, assign TEACHER to the intended teacher account.
Do not deploy the old shared demonstration teacher password.

## Local development

Run the frontend with npm ci followed by npm start from frontend/.
In a separate PowerShell terminal in backend/, set DB_PASSWORD privately and
run .\mvnw.cmd spring-boot:run for the local database configuration.
For TiDB testing set DB_URL, DB_USERNAME and DB_PASSWORD and run:

    .\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=cloudtest"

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
/profile and /teacher-review. Check registration, session login, admission
submission, both document uploads, teacher remarks, replacement and decisions.
Test document downloads and a non-owner's denied access. Old /student CRUD
endpoints are denied in production; admissions endpoints retain role checks
and CSRF protection. A free Render instance may sleep and restart; in-memory
login sessions are lost on restart. Documents and accounts persist in TiDB.

No cloud deployment has been performed by preparing these files.
