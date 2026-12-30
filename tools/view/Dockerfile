FROM python:3.12-slim
WORKDIR /app
COPY --chmod=0444 recording.py relay.py ./
RUN mkdir /data && chown 65534:65534 /data
USER 65534:65534
ENV VIEW_STORE=/data VIEW_BIND=0.0.0.0 PYTHONDONTWRITEBYTECODE=1
EXPOSE 8787
CMD ["python", "relay.py"]
