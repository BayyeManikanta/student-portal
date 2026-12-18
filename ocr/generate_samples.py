"""Generate fictional, visibly labelled test uploads. Never use these for real admission."""
from pathlib import Path
from PIL import Image, ImageDraw, ImageFont
from test_reviewer import memo

out = Path(__file__).parent / "samples"
out.mkdir(exist_ok=True)
try:
    font = ImageFont.truetype("arial.ttf", 28)
except OSError:
    font = ImageFont.load_default(size=28)
for filename, text in {
    "class10-demo": memo(),
    "intermediate-demo": memo("Higher Secondary Certificate"),
    "diploma-demo": memo("Consolidated Diploma all semesters"),
    "unreadable-demo": "",
    "class10-49-demo": memo(percentage="49").replace("English 80\nMathematics 75\nScience 70", "English 49\nMathematics 49\nScience 49"),
    "class10-50-demo": memo(percentage="50").replace("English 80\nMathematics 75\nScience 70", "English 50\nMathematics 50\nScience 50"),
    "unrelated-resume": "Resume\nDemo Person\nSeeking a software developer position\nSkills: Java Python React\nProjects: Student Portal\nThis is not an academic marks memo.",
}.items():
    image = Image.new("RGB", (1400, 1700), "white")
    draw = ImageDraw.Draw(image)
    draw.multiline_text((60, 60), "FICTIONAL DEMO - NOT AN ISSUED DOCUMENT\n\n" + text, font=font, fill="black", spacing=18)
    image.save(out / (filename + ".png"))
    image.save(out / (filename + ".pdf"), "PDF", resolution=120)
print("Created fictional sample PDFs and PNGs in ocr/samples")
