# Automated marks memo review — development branch

This implementation uses local Tesseract OCR and a conservative rule-based document
classifier, not a trained general-purpose document classifier or an LLM agent.
No paid API or cloud AI credentials are required. No chatbot is needed for the
first version; structured findings explain corrections. Broad board names are
allowed, but universal board/language recognition and authenticity are NOT claimed.

## What changed

* `ocr/reviewer.py`: reads stdin JSON, rasterises PDFs with PDFium, OCRs PNG/JPEG
  and all PDF pages, classifies qualification and extracts explicitly labelled
  name, board, roll, passing year, aggregate percentage/CGPA and final result.
  Subjects are recognised as vocabulary, not a verified per-subject marks table.
* `LocalMemoReader.java`: runs the local reader with a timeout, bounded output,
  and one concurrent OCR process. Fails closed on missing dependencies or errors.
* `AutomatedAdmissionReview.java`: both new/replacement upload paths validate
  before accepting originals; records reasons and hashes; compares memo fields
  with the form; preserves an old original if a replacement fails.
* `AdmissionPolicy.java`: decisions use the explicitly selected demo policy:
  final PASS for both memos and aggregate percentage >=50 for each. No CGPA
  conversion is guessed. Mismatch, missing evidence, reader failure, or unknown
  qualification always means NEEDS_CORRECTION, never an automatic final rejection.
* `AutomatedReview.js`, `AdmissionForm.js`: dashboard findings, missing-memo
  upload/replacement, prefilled form correction, and explicit resubmission.
* `DocumentRetention.java`: optional original-file cleanup for terminal apps;
  disabled until a retention period is deliberately configured.
* Manual teacher review is removed. Retired URLs are denied for every role.
  Student review, privacy administration and owner-only historical notes remain.

## Required setup (Windows, local test database first)

1. Run `database/002_automated_review.sql` once in Workbench. It explicitly uses
   `student_portal_test`, adds status/columns, and creates `document_verifications`.
   Back up a real database before a separately planned production migration.
   Do not start this version with `ddl-auto=update` against a live database.
2. Install Python 3.11+ and Tesseract following its installation documentation:
   https://tesseract-ocr.github.io/tessdoc/Installation.html
   Tesseract is a separately installed executable, not supplied by pip. Set the
   actual path, e.g. `$env:TESSERACT_CMD = 'C:\Program Files\Tesseract-OCR\tesseract.exe'`.
3. From the project root:

   ```powershell
   python -m venv ocr\.venv
   .\ocr\.venv\Scripts\python.exe -m pip install -r ocr\requirements.txt
   .\ocr\.venv\Scripts\python.exe ocr\generate_samples.py
   ```

4. In the SAME PowerShell terminal, set your existing DB_URL, DB_USERNAME and
   DB_PASSWORD privately. DB_URL must target `/student_portal_test?sslMode=VERIFY_IDENTITY`.
   No keys/passwords belong in React, git, screenshots, or this guide.
5. Stop the old backend, then run:

   ```powershell
   .\scripts\start-automated-review.ps1
   ```

6. Run React from `frontend` with `npm.cmd start` on port 3000. Register a dummy
   student in the test database. For the generated samples use Demo Student,
   Board of Secondary Education, DEMO1234, passing year 2024, percentage 75 in
   both education sections, qualifying exam INTERMEDIATE (or DIPLOMA for the
   final diploma sample). Complete remaining required form fields with dummy data.
7. Validate real board formats before real use. Autonomous decisions are now the
   sole workflow; disabling either review or automatic decisions prevents startup.

## Processing and statuses

Application is saved first, then memos are uploaded one at a time. Missing memos
mean NEEDS_CORRECTION. A VALID upload is stored; unrelated/wrong/uncertain uploads
return HTTP 422 with a safe message and are not stored as accepted originals.
Worker outages return 503; retry later. Every attempt records its latest
assessment per application/document type; no full OCR text is retained. Existing
unverified legacy documents require re-upload before automated approval.

Uploads stage their findings without final approval/rejection, so a multi-file
correction can finish before a terminal decision. After successful form uploads,
React automatically calls the final review endpoint. Dashboard replacements use
the Review / resubmit checks button after replacements finish.

After both current files have matching hash-bound assessments and all consistency
checks pass: policy passes -> APPROVED; explicit PASS/percentage rule fails ->
REJECTED. Automatic decisions are required; uploads remain staged until submission finishes. Accepted content is not proof of
issuer authenticity. A forged but plausible memo can evade OCR/content checks.

Details correction reuses all existing backend field validation, keeps the same
application/account ID, and resets the review. Complete replacements before
clicking Review / resubmit checks. Rejected/approved/cancelled applications cannot
be silently edited. A disputed extraction/decision can be raised through Privacy
Centre; a dedicated admission appeal/reopen process is a future enhancement.

## API additions

All endpoints below require STUDENT, CSRF for POST, and backend ownership:

* GET `/admissions/mine/{id}/automated-review`: latest structured report.
* POST same URL: reevaluate current saved assessments against the current form.
* GET `/admissions/mine/{id}/details`: owner's application form values.
* POST `/admissions/mine/{id}/resubmit`: validated details correction.
* Existing upload and replace URLs use the same reader and safety checks.
* Public GET `/admissions/review-configuration`: feature flags only, no secrets.

New files: `document_verifications` stores SHA-256, assessment JSON and UTC time.
Application stores latest decision JSON and UTC time. These contain personal
information; restrict backups/database access and define their retention too.
This is latest-state tracking, not an immutable decision audit ledger.

## Configuration

| Environment variable | Default | Meaning |
|---|---|---|
| ADMISSION_REVIEW_ENABLED | true | Required: manual review no longer exists; false prevents startup |
| ADMISSION_AUTO_APPROVE | true | Required: false prevents startup after manual review removal |
| ADMISSION_MINIMUM_TENTH | 50 | Inclusive minimum aggregate percentage |
| ADMISSION_MINIMUM_QUALIFYING | 50 | Inclusive minimum aggregate percentage |
| ADMISSION_POLICY_VERSION | demo-50-v1 | Record a version when changing policy |
| OCR_PYTHON | python | Python executable with installed dependencies |
| OCR_SCRIPT | ../ocr/reviewer.py | Reader path relative to backend working directory |
| TESSERACT_CMD | tesseract | Tesseract executable |
| OCR_LANGUAGES | eng | Installed Tesseract language packs, e.g. eng+tel |
| OCR_MIN_CONFIDENCE | 85 | Minimum mean Tesseract word confidence (not an accuracy guarantee) |
| DOCUMENT_RETENTION_DAYS | 0 | Zero disables cleanup; positive number explicitly enables deleting originals of terminal apps older than that many days |

`DocumentRetention` runs 02:15 UTC. It deletes originals, not applications,
assessments, privacy records, logs or backups. Choose periods based on actual
requirements; there is no invented mandatory 30/90-day period. Cleanup cannot
recover erased originals. Never enable it on live data without a retention plan.

## Acceptance tests

```powershell
cd ocr
.\.venv\Scripts\python.exe -m unittest -v test_reviewer test_uploads
cd ..\backend
.\mvnw.cmd '-Dtest=AdmissionPolicyTests,AutomatedReviewSecurityTests' test
cd ..\frontend
npm.cmd run build
```

Use generated fictional PNG/PDF memos and unrelated resume to test real OCR:

1. Two recognised, matching 75% PASS memos -> APPROVED under enabled demo policy.
2. Exactly 50% -> eligible; 49.99% with otherwise complete matching evidence -> REJECTED.
3. Wrong category, resume, Aadhaar, invoice, photo, or mixed unrelated pages -> not accepted.
4. Blur, encryption, corruption, unsupported language/format, >6 pages -> correction; never approval.
5. Missing final result, only semester Diploma or CGPA conversion absent -> correction.
6. Name/roll/board/year/percentage mismatch -> correction even if marks are below threshold.
7. Stop/remove OCR executable -> 503 with no automatic approval or final rejection.
8. Invalid replacement leaves previous original intact and blocks automatic approval.
9. A second student cannot GET details/review or POST review/upload/correction for the first.
10. Missing CSRF fails. Student/privacy-admin roles retain their boundaries; former teacher roles cannot log in.
11. Repeated/concurrent decisions cannot change an already terminal application.
12. Retired teacher URLs must be denied, old teacher credentials must fail login,
    and student review and privacy administration must remain available.

Do not claim these manual acceptance tests passed merely because unit tests passed.

## Deployment and resource limits

Docker now installs Python, PDFium/Pillow and Tesseract English with the Java app.
This increases image size and RAM/CPU consumption. Processing a page is bounded
but may exceed the free Render instance's memory/response budget. No paid AI calls
are used, but always-on infrastructure is not guaranteed free. Start with local
testing; benchmark before changing hosting. Heavy use needs a separate isolated
worker/queue, resource limits, per-account rate limits and sufficient memory.

Do not expose the reader as a public HTTP service or enable remote model calls.
PDF rasterisation does not execute PDF JavaScript, but native parsers are not a
malware scanner or OS sandbox. Use maintained dependencies, unprivileged/container
isolation and a malware scanner before accepting untrusted production documents.
Temporary rendered pages are removed after each OCR operation; normal disk deletion
is not cryptographic erasure. Files are not sent to an external AI provider.

Apply a reviewed migration to production, build/test the container and verify the
complete workflow in staging before push/deploy. Manual review is removed in this
branch; no TEACHER_REVIEW_ENABLED flag can restore it. No live database changes,
pushes or deployment are performed. A backend restart invalidates local sessions.
Former teacher account rows and historical remarks are retained, not deleted or
promoted to another role. Only STUDENT and PRIVACY_ADMIN are supported for login.
The -DisableTeacherReview switch is removed; start the script without arguments.

## Known recognition limitations

The baseline recognises academic vocabulary and explicit English labels; it is
not trained on every board layout. It will produce false corrections on unfamiliar
layouts/names/board headings. Languages need installed OCR packs and additional
classification/extraction rules. It does not verify issuer signatures/QR codes,
identify sophisticated forgery, parse all per-subject tables or provide a measured
accuracy rate. Evaluate on diverse authorised/anonymised samples before expansion.
OCR confidence is heuristic, not calibrated certainty. Requirements for universal
board support, stronger semantic classification and production admission decisions
remain validation/development work; this is a conservative free baseline.

## Verification during implementation

* React production build passed after manual-review removal.
* Java main and test sources compiled with JDK 21.
* 16 ordinary JUnit test methods passed through an offline local runner with
  their lifecycle methods and a preloaded test instrumentation agent. These cover
  retired API denial (including existing teacher sessions), supported login roles,
  public student registration, student/privacy-admin boundaries, ownership and
  deterministic policy outcomes. No database was used by these runtime checks.
* Standard Maven Surefire execution remains blocked by an uncached
  surefire-junit-platform dependency in offline mode; do not report it as passed.
  With dependencies available, run the three test classes listed below normally.
* The 13 Python classification/file-processing tests passed. Additional real
  Tesseract checks recognised the fictional Class 10/Intermediate and 49/50 percent
  fixtures, rejected a fictional resume and marked a blank fixture UNCERTAIN.
* Local browser tests observed eligible approval, 49 percent rejection, 50 percent
  approval, mismatch correction, unrelated/unreadable handling, OCR outage and
  recovery, Diploma recognition, ownership read/write denial, and terminal edit
  protection. These are controlled fictional tests, not board-wide accuracy proof.
* The final teacher-removal browser smoke test and database migration 003 still
  need to be performed. Docker and production deployment remain unverified.

Normal targeted test command from backend/ when test dependencies are available:

```powershell
.\mvnw.cmd '-Dtest=RemovedTeacherAccessTests,AdmissionPolicyTests,AutomatedReviewSecurityTests' test
```

## Manual-review removal

Removed TeacherReview.js, the teacher menu, manual decision/remark clients,
TeacherReviewController, AdmissionReviewController and the repository manual
decision writer. The old frontend URL redirects to the profile; backend retired
URLs are denied explicitly. Existing notes are owner-only, read-only and hidden
when empty. Apply database/003_retire_teacher_role.sql to disable legacy account roles without deleting accounts or admission records.
Automatic decisions and review default to true and must remain enabled; the local
script uses your demo policy. Setting either flag false stops startup instead of
falling back to a manual process. OCR outages stay correctable.

After restarting the backend, verify an existing STUDENT can sign in and review
a demo application; a PRIVACY_ADMIN can still access privacy requests; a legacy
TEACHER cannot sign in. Repeat old review URLs with a valid student session: 403.
No manual teacher page should appear in the student dashboard. Broader real-board
recognition and production legal review remain separate work.

Database migration 003 is idempotent: TEACHER/ROLE_TEACHER become DISABLED. It
keeps the account rows and all admission records, with no promotion to another
role. The historical teacher_email column remains only for old note metadata,
mapped internally as authorEmail; no teacher functionality uses it. No live
migration was executed during code editing.
