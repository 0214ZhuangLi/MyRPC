package com.ganghuan.myRPCVersion4.client;


import rpc4.Server.common.RPCRequest;
import rpc4.Server.common.RPCResponse;

public interface RPCClient {
    RPCResponse sendRequest(RPCRequest request);
}
