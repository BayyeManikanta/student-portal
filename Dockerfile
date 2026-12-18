FROM node:22-bookworm-slim AS frontend
WORKDIR /frontend
COPY frontend/package*.json ./
RUN npm ci
COPY frontend/ ./
RUN npm run build

FROM maven:3.9-eclipse-temurin-21 AS backend
WORKDIR /backend
COPY backend/pom.xml ./
COPY backend/src ./src
COPY --from=frontend /frontend/build/ ./src/main/resources/static/
RUN mvn -B -DskipTests package

FROM eclipse-temurin:21-jre
RUN apt-get update && apt-get install -y --no-install-recommends python3 python3-venv tesseract-ocr tesseract-ocr-eng \
    && rm -rf /var/lib/apt/lists/*
COPY ocr/requirements.txt /opt/ocr/requirements.txt
RUN python3 -m venv /opt/ocr/venv && /opt/ocr/venv/bin/pip install --no-cache-dir -r /opt/ocr/requirements.txt
COPY ocr/reviewer.py /opt/ocr/reviewer.py
COPY ocr/smoke_test.py /opt/ocr/smoke_test.py
ENV OCR_PYTHON=/opt/ocr/venv/bin/python
ENV OCR_SCRIPT=/opt/ocr/reviewer.py
ENV TESSERACT_CMD=/usr/bin/tesseract
ENV OCR_LANGUAGES=eng
ENV OCR_TIMEOUT_SECONDS=45
ENV OMP_THREAD_LIMIT=1
WORKDIR /app
COPY --from=backend /backend/target/studentportal-0.0.1-SNAPSHOT.jar /app/app.jar
ENV SPRING_PROFILES_ACTIVE=prod
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=60 -XX:+UseSerialGC"
RUN useradd --system --uid 10001 --create-home portal
USER portal
# Fail the image build if the non-root runtime cannot load the OCR dependencies.
RUN /opt/ocr/venv/bin/python -c "import PIL, pypdfium2; print('OCR imports OK')" \
    && /usr/bin/tesseract --version >/dev/null \
    && test -r /app/app.jar
RUN /opt/ocr/venv/bin/python /opt/ocr/smoke_test.py
EXPOSE 10000
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
