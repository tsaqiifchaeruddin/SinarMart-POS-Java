package id.sinarmart.common.dto;

public class ServerLogRow {
    public long id;
    public String idempotencyKey;
    public String event;
    public String message;
    public String createdAt;
}
