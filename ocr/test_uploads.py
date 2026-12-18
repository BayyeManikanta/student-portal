import io
import unittest
from unittest.mock import patch
from PIL import Image
from reviewer import extract_pages, classify_texts
from test_reviewer import memo

class UploadTests(unittest.TestCase):
    def image_bytes(self, format):
        output = io.BytesIO()
        Image.new("RGB", (800, 1100), "white").save(output, format=format)
        return output.getvalue()

    def test_corrupt_image_is_not_read_as_text(self):
        with self.assertRaises(Exception):
            extract_pages(b"\x89PNG\r\n\x1a\nnot-a-valid-image", "image/png")

    def test_image_content_goes_through_ocr(self):
        with patch("reviewer.ocr_image", return_value=memo()) as ocr:
            result = classify_texts(extract_pages(self.image_bytes("PNG"), "image/png"), "CLASS_10")
            self.assertEqual(result["verdict"], "VALID")
            ocr.assert_called_once()

    def test_pdf_rasterises_pages_for_ocr(self):
        with patch("reviewer.ocr_image", return_value=memo()) as ocr:
            result = classify_texts(extract_pages(self.image_bytes("PDF"), "application/pdf"), "CLASS_10")
            self.assertEqual(result["verdict"], "VALID")
            ocr.assert_called_once()

    def test_ocr_outage_does_not_fall_back_to_accepting_file(self):
        with patch("reviewer.ocr_image", side_effect=FileNotFoundError("tesseract")):
            with self.assertRaises(FileNotFoundError):
                extract_pages(self.image_bytes("PNG"), "image/png")

if __name__ == "__main__":
    unittest.main()
