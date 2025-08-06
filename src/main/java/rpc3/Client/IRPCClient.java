package rpc3.Client;

import rpc3.entity.RPCRequest;
import rpc3.entity.RPCResponse;

public interface IRPCClient {
    RPCResponse sendRequest(RPCRequest response);
}
