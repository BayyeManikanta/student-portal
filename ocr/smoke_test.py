"""Exercise real OCR on fictional content; safe for a non-root Docker build."""
import base64
import io
import json
from pathlib import Path
import subprocess
import sys
from PIL import Image, ImageDraw, ImageFont


def main():
    image = Image.new("RGB", (1400, 1700), "white")
    text = """FICTIONAL DEMO - NOT AN ISSUED DOCUMENT

Board: Board of Secondary Education
Secondary School Certificate
Statement of Marks
Student Name: Demo Student
Roll Number: DEMO1234
Passing Year: 2024
English 80
Mathematics 75
Science 70
Overall Percentage: 75
Final Result: PASS
"""
    ImageDraw.Draw(image).multiline_text((60, 60), text,
            font=ImageFont.load_default(size=30), fill="black", spacing=18)
    for format_name, content_type in (("PNG", "image/png"), ("PDF", "application/pdf")):
        data = io.BytesIO()
        image.save(data, format_name, **({"resolution": 120} if format_name == "PDF" else {}))
        payload = dict(data=base64.b64encode(data.getvalue()).decode("ascii"),
                       contentType=content_type, expected="CLASS_10")
        completed = subprocess.run([sys.executable, str(Path(__file__).with_name("reviewer.py"))],
                input=json.dumps(payload), text=True, capture_output=True, timeout=90, check=True)
        result = json.loads(completed.stdout)
        if result.get("verdict") != "VALID" or result.get("percentage") != 75 or result.get("result") != "PASS":
            # Input is generated above; never use this diagnostic for student documents.
            print("Fictional OCR smoke test failed:", format_name, result.get("verdict"), file=sys.stderr)
            allowed = ("OCR_TIMEOUT", "OCR_EXECUTABLE_MISSING", "OCR_DEPENDENCY_MISSING",
                       "OCR_PROCESS_FAILED", "OCR_PROCESS_KILLED", "OCR_IO_FAILURE", "OCR_INTERNAL_ERROR")
            for code in allowed:
                if "MEMO_FAILURE:" + code in completed.stderr:
                    print("Safe diagnostic:", code, file=sys.stderr)
            raise SystemExit(1)
        print("Real OCR smoke test passed:", format_name, "VALID, PASS, 75%")


if __name__ == "__main__":
    main()
