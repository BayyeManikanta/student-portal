$ErrorActionPreference = 'Stop'
$projectRoot = Split-Path -Parent $PSScriptRoot
$pythonPath = Join-Path $projectRoot 'ocr\.venv\Scripts\python.exe'
$scriptPath = Join-Path $projectRoot 'ocr\reviewer.py'
if (-not (Test-Path -LiteralPath $pythonPath)) {
    throw 'Create ocr\.venv and install ocr\requirements.txt first. See AUTOMATED_REVIEW.md.'
}
if (-not $env:TESSERACT_CMD) {
    $command = Get-Command tesseract -ErrorAction SilentlyContinue
    if ($command) { $env:TESSERACT_CMD = $command.Source }
}
if (-not $env:TESSERACT_CMD -or -not (Test-Path -LiteralPath $env:TESSERACT_CMD)) {
    throw 'Install Tesseract and set TESSERACT_CMD to its executable. See AUTOMATED_REVIEW.md.'
}
if ($env:DB_URL -notmatch '/student_portal_test(?:\?|$)') {
    throw 'Set DB_URL to the student_portal_test database before running this development script.'
}
if (-not $env:DB_USERNAME -or -not $env:DB_PASSWORD) {
    throw 'Set DB_USERNAME and DB_PASSWORD privately in this terminal first.'
}
$env:OCR_PYTHON = $pythonPath
$env:OCR_SCRIPT = $scriptPath
$env:ADMISSION_REVIEW_ENABLED = 'true'
$env:ADMISSION_AUTO_APPROVE = 'true'
$env:ADMISSION_MINIMUM_TENTH = '50'
$env:ADMISSION_MINIMUM_QUALIFYING = '50'
$env:ADMISSION_POLICY_VERSION = 'demo-50-v1'
Push-Location -LiteralPath (Join-Path $projectRoot 'backend')
try { & .\mvnw.cmd spring-boot:run '-Dspring-boot.run.profiles=cloudtest' }
finally { Pop-Location }
