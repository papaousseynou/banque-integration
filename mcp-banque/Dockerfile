FROM python:3.12-slim
WORKDIR /app
COPY requirements.txt .
RUN --mount=type=cache,target=/root/.cache/pip \
    pip install --only-binary=:all: --timeout 60 --retries 6 -r requirements.txt
COPY server.py demo.py ./
CMD ["python", "server.py"]
