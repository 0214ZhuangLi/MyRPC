package rpc8.client;

import rpc8.pojo.RPCResponse;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

public class UnprocessedRequests {
    private static final ConcurrentHashMap<String, CompletableFuture<RPCResponse>> unprocessedRequests = new ConcurrentHashMap<>();

    public static void put(String requestId, CompletableFuture<RPCResponse> future){
        unprocessedRequests.put(requestId, future);
    }

    public static void complete(String requestId, RPCResponse response){
        CompletableFuture<RPCResponse> future = unprocessedRequests.remove(requestId);
        if(future != null){
            future.complete(response);
        }
    }

    /**
     * 移除未处理的请求
     * @param requestId 请求ID
     * @return 被移除的CompletableFuture，如果不存在则返回null
     */
    public static CompletableFuture<RPCResponse> remove(String requestId){
        return unprocessedRequests.remove(requestId);
    }

    /**
     * 检查是否包含指定的请求ID
     * @param requestId 请求ID
     * @return 如果包含返回true，否则返回false
     */
    public static boolean contains(String requestId){
        return unprocessedRequests.containsKey(requestId);
    }

    /**
     * 获取当前未处理请求的数量
     * @return 未处理请求的数量
     */
    public static int size(){
        return unprocessedRequests.size();
    }

    /**
     * 清空所有未处理的请求
     */
    public static void clear(){
        unprocessedRequests.clear();
    }
}