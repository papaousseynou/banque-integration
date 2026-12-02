FROM python:3.12-slim
WORKDIR /app
COPY requirements.txt .
RUN pip install --no-cache-dir --timeout 60 --retries 6 -r requirements.txt
COPY server.py demo.py ./
CMD ["python", "server.py"]
