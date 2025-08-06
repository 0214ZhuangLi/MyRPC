package rpc7.Client;

import rpc7.entity.RPCResponse;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

public class UnprocessedRequests {
    private static final ConcurrentHashMap<String, CompletableFuture<RPCResponse>> unprocessedRequests = new ConcurrentHashMap<>();
    public static void put(String requestId, CompletableFuture<RPCResponse> future){
        unprocessedRequests.put(requestId,future);
    }


    public static void complete(String requestId, RPCResponse response){
        CompletableFuture<RPCResponse> future = unprocessedRequests.remove(requestId);
        if(future!=null){
            future.complete(response);
        }
    }
}
