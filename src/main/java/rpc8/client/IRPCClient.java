package rpc8.client;


import rpc8.pojo.RPCRequest;
import rpc8.pojo.RPCResponse;

public interface IRPCClient {
    RPCResponse sendRequest(RPCRequest response);
}
