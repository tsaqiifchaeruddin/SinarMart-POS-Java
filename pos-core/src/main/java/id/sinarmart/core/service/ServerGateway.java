package id.sinarmart.core.service;

import id.sinarmart.common.dto.ReturPayload;
import id.sinarmart.common.dto.SyncResponse;
import id.sinarmart.common.dto.TransaksiPayload;

public interface ServerGateway {
    boolean online() throws Exception;

    SyncResponse kirimTransaksi(TransaksiPayload payload) throws Exception;

    SyncResponse kirimRetur(ReturPayload payload) throws Exception;
}
