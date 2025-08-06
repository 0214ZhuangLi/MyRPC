package rpc5.Client;

import rpc5.entity.RPCRequest;
import rpc5.entity.RPCResponse;

public interface IRPCClient {
    RPCResponse sendRequest(RPCRequest response);
}
