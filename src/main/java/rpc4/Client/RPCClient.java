package rpc4.Client;

import rpc4.common.RPCRequest;
import rpc4.common.RPCResponse;

public interface RPCClient {
    RPCResponse sendRequest(RPCRequest response);
}
