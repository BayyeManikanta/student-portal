"""Local OCR + conservative document classifier. No cloud calls or raw-text logging.

One JSON request on stdin; one bounded JSON assessment on stdout. This is a
baseline classifier, not issuer/authenticity verification or universal recognition.
"""
import base64
import csv
import io
import json
import os
import re
import subprocess
import sys
import tempfile
from pathlib import Path

VERSION = "ocr-rules-1"
MAX_BYTES = 5 * 1024 * 1024
MAX_PAGES = 6


def assessment(verdict, reasons, **fields):
    return dict(verdict=verdict, reasons=reasons, engineVersion=VERSION,
                authenticityVerified=False, **fields)


def labelled(text, labels):
    # Only explicitly labelled values. Never fill missing evidence from the form.
    for label in labels:
        match = re.search(r"(?im)^\s*(?:" + label + r")\s*[:=\-]\s*([^\r\n]{1,160})", text)
        if match:
            return match.group(1).strip()
    return None


def classify_texts(pages, expected):
    text = "\n".join(pages)
    if not text.strip() or len(re.sub(r"\W", "", text)) < 80:
        return assessment("UNCERTAIN", ["Document is unreadable or contains too little academic information. Upload a clearer complete memo."])
    subject_words = r"mathematics|physics|chemistry|english|telugu|hindi|science|social|biology|engineering|mechanics|electrical|electronics|programming|computer|workshop|drawing|accountancy|economics|history|geography|language|practical|theory"
    for page in pages:
        lower = page.lower()
        negative = bool(re.search(r"\baadhaar\b|unique identification authority|curriculum vitae|\bresume\b|tax invoice|driving licen[cs]e|birth certificate|transfer certificate", lower))
        marks = bool(re.search(r"marks|grades?|gpa|percentage|credits?", lower))
        subjects = len(set(re.findall(subject_words, lower)))
        if negative:
            return assessment("UNRELATED", ["This upload contains an unrelated identity, resume, invoice, or certificate page. Upload only the required marks memo."])
        if subjects < 2 or not marks:
            return assessment("UNCERTAIN", ["Every page must contain recognisable academic results. Remove unrelated pages or upload a clearer complete memo."])
    lower = text.lower()
    qualification = None
    # Check XII/senior before generic secondary/SSC to avoid category confusion.
    if re.search(r"diploma|state board of technical|polytechnic", lower):
        qualification = "DIPLOMA"
    elif re.search(r"intermediate|higher secondary|senior secondary|class\s*(?:12|xii)\b|\b(?:hsc|puc|aissce)\b", lower):
        qualification = "INTERMEDIATE"
    elif re.search(r"secondary school|class\s*(?:10|x)\b|\b(?:ssc|sslc|icse|ais[s]?e)\b", lower):
        qualification = "CLASS_10"
    if qualification is None:
        return assessment("UNCERTAIN", ["Could not identify Class 10, Class 12/Intermediate, or Diploma qualification. This format needs verification."])
    if qualification != expected:
        return assessment("WRONG_TYPE", ["The qualification on this memo does not match the selected upload section."], qualification=qualification)
    name = labelled(text, [r"(?:candidate(?:'s)?|student(?:'s)?)\s*name", r"name of (?:the )?(?:candidate|student)"])
    roll = labelled(text, [r"(?:hall\s*ticket|roll|register|registration|enrolment|enrollment)\s*(?:number|no\.?|#)"])
    roll = re.match(r"[\w/\-]+", roll).group(0) if roll and re.match(r"[\w/\-]+", roll) else None
    board = labelled(text, [r"board(?: / university)?", r"university", r"awarding (?:body|institution)"])
    if not board:
        board = next((line.strip()[:160] for line in pages[0].splitlines()
                      if re.search(r"board of|university|council for", line, re.I)), None)
    year_value = labelled(text, [r"(?:year of passing|passing year|examination year)"])
    year = re.search(r"\b(?:19|20)\d{2}\b", year_value or "")
    percentage_value = labelled(text, [r"(?:overall|aggregate|total)\s*percentage", r"percentage(?: of marks)?"])
    pct = re.fullmatch(r"(100(?:\.0+)?|\d{1,2}(?:\.\d{1,2})?)\s*%?", percentage_value or "")
    cgpa_value = labelled(text, [r"(?:overall|cumulative)\s*cgpa", r"cgpa"])
    cgpa = re.fullmatch(r"(\d{1,2}(?:\.\d{1,2})?)", cgpa_value or "")
    result_value = labelled(text, [r"(?:overall|final)\s*result", r"result", r"result status"])
    result = None
    if result_value:
        if re.fullmatch(r"pass(?:ed)?(?:\s+(?:with distinction|first class|second class))?", result_value, re.I):
            result = "PASS"
        elif re.fullmatch(r"fail(?:ed)?", result_value, re.I):
            result = "FAIL"
    # Do not treat a semester grade card as evidence of completing a diploma.
    diploma_final = qualification != "DIPLOMA" or bool(re.search(r"consolidated|final diploma|all semesters|cumulative statement", lower))
    subjects = sorted(set(re.findall(subject_words, lower)))
    fields = dict(qualification=qualification, name=name, board=board, rollNumber=roll,
                  passingYear=int(year.group(0)) if year else None,
                  percentage=float(pct.group(1)) if pct else None,
                  cgpa=float(cgpa.group(1)) if cgpa else None,
                  result=result, subjects=subjects)
    missing = [label for label, value in [("student name", name), ("board/university", board),
               ("roll number", roll), ("passing year", year), ("explicit final pass/fail result", result)] if not value]
    if not diploma_final:
        missing.append("consolidated/final Diploma results")
    if missing:
        return assessment("UNCERTAIN", ["Could not reliably extract " + ", ".join(missing) + ". Provide a clear final memo; unsupported formats cannot be automatically accepted."], **fields)
    return assessment("VALID", ["Academic memo content recognised. Issuer authenticity has not been verified."], **fields)


def ocr_timeout_seconds():
    try:
        seconds = float(os.environ.get("OCR_TIMEOUT_SECONDS", "45"))
    except ValueError:
        raise RuntimeError("Invalid OCR timeout configuration") from None
    if not 5 <= seconds <= 60:
        raise RuntimeError("OCR timeout must be between 5 and 60 seconds")
    return seconds


def ocr_image(image):
    from PIL import Image, ImageOps
    if image.width * image.height > 16_000_000:
        raise ValueError("Image resolution is too large; upload a smaller readable scan.")
    image = ImageOps.exif_transpose(image).convert("RGB")
    with tempfile.TemporaryDirectory(prefix="memo-") as directory:
        path = Path(directory) / "page.png"
        image.save(path)
        result = subprocess.run([os.environ.get("TESSERACT_CMD", "tesseract"), str(path), "stdout",
                                 "-l", os.environ.get("OCR_LANGUAGES", "eng"), "--psm", "3", "tsv"],
                                capture_output=True, timeout=ocr_timeout_seconds(), check=True)
        rows = csv.DictReader(io.StringIO(result.stdout.decode("utf-8", errors="replace")), delimiter="\t")
        lines, confidences = {}, []
        for row in rows:
            word = (row.get("text") or "").strip()
            if not word: continue
            confidence = float(row["conf"])
            if confidence < 0: continue
            confidences.append(confidence)
            key = tuple(row[k] for k in ("page_num", "block_num", "par_num", "line_num"))
            lines.setdefault(key, []).append(word)
        if not confidences or sum(confidences) / len(confidences) < float(os.environ.get("OCR_MIN_CONFIDENCE", "85")):
            raise ValueError("OCR confidence is too low. Upload a clearer, correctly oriented memo.")
        return "\n".join(" ".join(words) for words in lines.values())[:30000]


def extract_pages(data, content_type):
    from PIL import Image
    Image.MAX_IMAGE_PIXELS = 16_000_000
    if content_type == "application/pdf":
        import pypdfium2 as pdfium
        with pdfium.PdfDocument(data) as pdf:
            if len(pdf) == 0 or len(pdf) > MAX_PAGES:
                raise ValueError("Upload a complete memo with 1 to 6 pages.")
            texts = []
            for i in range(len(pdf)):
                page = pdf[i]
                try:
                    width, height = page.get_size()
                    if width <= 0 or height <= 0 or width * height * 4 > 16_000_000:
                        raise ValueError("PDF page dimensions exceed the processing limit.")
                    # Rasterise all pages: invisible/selectable text is not trusted as evidence.
                    bitmap = page.render(scale=2)
                    try:
                        texts.append(ocr_image(bitmap.to_pil()))
                    finally:
                        bitmap.close()
                finally:
                    page.close()
            return texts
    with Image.open(io.BytesIO(data)) as image:
        if image.format not in ("JPEG", "PNG") or getattr(image, "n_frames", 1) != 1:
            raise ValueError("Upload a single PNG/JPEG image or PDF memo.")
        return [ocr_image(image)]


def main():
    try:
        payload = json.loads(sys.stdin.buffer.read(7_100_000))
        data = base64.b64decode(payload["data"], validate=True)
        if not data or len(data) > MAX_BYTES:
            raise ValueError("Upload a nonempty memo of at most 5 MB.")
        if payload["expected"] not in ("CLASS_10", "INTERMEDIATE", "DIPLOMA"):
            raise ValueError("Select a supported qualifying examination.")
        result = classify_texts(extract_pages(data, payload["contentType"]), payload["expected"])
    except ValueError as error:
        result = assessment("UNCERTAIN", [str(error)[:250]])
    except Exception as failure:
        # Emit a fixed diagnostic code only: never the exception, command, or document.
        if isinstance(failure, subprocess.TimeoutExpired):
            code = "OCR_TIMEOUT"
        elif isinstance(failure, FileNotFoundError):
            code = "OCR_EXECUTABLE_MISSING"
        elif isinstance(failure, ImportError):
            code = "OCR_DEPENDENCY_MISSING"
        elif isinstance(failure, subprocess.CalledProcessError):
            code = "OCR_PROCESS_KILLED" if failure.returncode < 0 else "OCR_PROCESS_FAILED"
        elif isinstance(failure, OSError):
            code = "OCR_IO_FAILURE"
        else:
            code = "OCR_INTERNAL_ERROR"
        print("MEMO_FAILURE:" + code, file=sys.stderr)
        result = assessment("UNAVAILABLE", ["Local document reader is unavailable or timed out. Retry later; this is not an admission rejection."])
    print(json.dumps(result, ensure_ascii=True))


if __name__ == "__main__":
    main()
