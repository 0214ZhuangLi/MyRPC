package rpc6.Client;

import rpc6.entity.RPCRequest;
import rpc6.entity.RPCResponse;

public interface IRPCClient {
    RPCResponse sendRequest(RPCRequest response);
}
