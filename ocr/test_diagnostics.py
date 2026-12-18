import base64
import io
import json
import os
import subprocess
from types import SimpleNamespace
import unittest
from unittest.mock import patch
import reviewer


class DiagnosticsTests(unittest.TestCase):
    def test_configured_timeout_remains_bounded(self):
        with patch.dict(os.environ, {"OCR_TIMEOUT_SECONDS": "45"}):
            self.assertEqual(45, reviewer.ocr_timeout_seconds())
        for value in ("0", "61", "NaN", "infinity", "invalid"):
            with self.subTest(value=value), patch.dict(os.environ, {"OCR_TIMEOUT_SECONDS": value}):
                with self.assertRaises(RuntimeError):
                    reviewer.ocr_timeout_seconds()

    def run_failure(self, exception, code):
        payload = json.dumps(dict(data=base64.b64encode(b"fixture").decode(),
                                  contentType="image/png", expected="CLASS_10")).encode()
        stdout, stderr = io.StringIO(), io.StringIO()
        with patch.object(reviewer.sys, "stdin", SimpleNamespace(buffer=io.BytesIO(payload))), \
             patch.object(reviewer.sys, "stdout", stdout), \
             patch.object(reviewer.sys, "stderr", stderr), \
             patch.object(reviewer, "extract_pages", side_effect=exception):
            reviewer.main()
        result = json.loads(stdout.getvalue())
        self.assertEqual("UNAVAILABLE", result["verdict"])
        self.assertEqual("MEMO_FAILURE:" + code + "\n", stderr.getvalue())
        self.assertNotIn("sensitive-example", stdout.getvalue() + stderr.getvalue())

    def test_timeout_has_only_a_fixed_diagnostic(self):
        self.run_failure(subprocess.TimeoutExpired("sensitive-example", 15), "OCR_TIMEOUT")

    def test_missing_executable_has_only_a_fixed_diagnostic(self):
        self.run_failure(FileNotFoundError("sensitive-example"), "OCR_EXECUTABLE_MISSING")

    def test_process_failure_never_logs_command_or_stderr(self):
        self.run_failure(subprocess.CalledProcessError(1, "sensitive-example", stderr=b"sensitive-example"), "OCR_PROCESS_FAILED")

    def test_killed_process_is_distinguished_from_nonzero_exit(self):
        self.run_failure(subprocess.CalledProcessError(-9, "sensitive-example"), "OCR_PROCESS_KILLED")

    def test_import_failure_has_only_a_fixed_diagnostic(self):
        self.run_failure(ImportError("sensitive-example"), "OCR_DEPENDENCY_MISSING")


if __name__ == "__main__":
    unittest.main()
