package id.sinarmart.core.model;

import id.sinarmart.common.model.JenisDokumen;
import id.sinarmart.common.model.StatusSync;

import java.time.LocalDateTime;

public class OutboxItem {
    private long id;
    private JenisDokumen jenis;
    private long refId;
    private String idempotencyKey;
    private String payload;
    private StatusSync status = StatusSync.MENUNGGU;
    private int attempts;
    private String lastError;
    private LocalDateTime nextAttempt;
    private LocalDateTime createdAt;
    private LocalDateTime sentAt;

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }
    public JenisDokumen getJenis() { return jenis; }
    public void setJenis(JenisDokumen jenis) { this.jenis = jenis; }
    public long getRefId() { return refId; }
    public void setRefId(long refId) { this.refId = refId; }
    public String getIdempotencyKey() { return idempotencyKey; }
    public void setIdempotencyKey(String idempotencyKey) { this.idempotencyKey = idempotencyKey; }
    public String getPayload() { return payload; }
    public void setPayload(String payload) { this.payload = payload; }
    public StatusSync getStatus() { return status; }
    public void setStatus(StatusSync status) { this.status = status; }
    public int getAttempts() { return attempts; }
    public void setAttempts(int attempts) { this.attempts = attempts; }
    public String getLastError() { return lastError; }
    public void setLastError(String lastError) { this.lastError = lastError; }
    public LocalDateTime getNextAttempt() { return nextAttempt; }
    public void setNextAttempt(LocalDateTime nextAttempt) { this.nextAttempt = nextAttempt; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getSentAt() { return sentAt; }
    public void setSentAt(LocalDateTime sentAt) { this.sentAt = sentAt; }
}
