package rpc7.Client;

import rpc7.entity.RPCRequest;
import rpc7.entity.RPCResponse;

public interface IRPCClient {
    RPCResponse sendRequest(RPCRequest response);
}
