package id.sinarmart.common.dto;

public class ServerDocument {
    public long id;
    public String entityType;
    public String idempotencyKey;
    public String referenceNumber;
    public String payload;
    public String receivedAt;
}
