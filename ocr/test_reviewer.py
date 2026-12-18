import unittest
from reviewer import classify_texts

def memo(qualification="Secondary School Certificate", result="PASS", percentage="75"):
    return f"""Board: Board of Secondary Education
{qualification}
Statement of Marks
Student Name: Demo Student
Roll Number: DEMO1234
Passing Year: 2024
English 80
Mathematics 75
Science 70
Overall Percentage: {percentage}
Final Result: {result}
"""

class ClassificationTests(unittest.TestCase):
    def test_marks_memo_evidence(self):
        result = classify_texts([memo()], "CLASS_10")
        self.assertEqual(result["verdict"], "VALID")
        self.assertEqual(result["percentage"], 75)
        self.assertFalse(result["authenticityVerified"])

    def test_wrong_section(self):
        self.assertEqual(classify_texts([memo("Higher Secondary Certificate")], "CLASS_10")["verdict"], "WRONG_TYPE")

    def test_resume_with_academic_words_is_rejected(self):
        self.assertEqual(classify_texts(["Resume\n" + memo()], "CLASS_10")["verdict"], "UNRELATED")

    def test_mixed_document_is_not_accepted(self):
        self.assertEqual(classify_texts([memo(), "Aadhaar unique identification authority " * 10], "CLASS_10")["verdict"], "UNRELATED")

    def test_blank_or_photo(self):
        self.assertEqual(classify_texts([""], "CLASS_10")["verdict"], "UNCERTAIN")

    def test_year_not_guessed_from_unlabelled_date(self):
        self.assertEqual(classify_texts([memo().replace("Passing Year: 2024", "Printed 2024")], "CLASS_10")["verdict"], "UNCERTAIN")

    def test_result_not_inferred_from_word_pass_in_instructions(self):
        self.assertEqual(classify_texts([memo().replace("Final Result: PASS", "Minimum pass mark is 35")], "CLASS_10")["verdict"], "UNCERTAIN")

    def test_diploma_semester_not_treated_as_final(self):
        self.assertEqual(classify_texts([memo("Diploma semester 2")], "DIPLOMA")["verdict"], "UNCERTAIN")

    def test_final_diploma_supported(self):
        self.assertEqual(classify_texts([memo("Consolidated Diploma all semesters")], "DIPLOMA")["verdict"], "VALID")

if __name__ == "__main__":
    unittest.main()
