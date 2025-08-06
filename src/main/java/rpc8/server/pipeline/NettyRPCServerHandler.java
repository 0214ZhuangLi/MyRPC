package rpc8.server.pipeline;

import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.SimpleChannelInboundHandler;
import lombok.AllArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import rpc8.pojo.RPCHeartbeat;
import rpc8.pojo.RPCRequest;
import rpc8.pojo.RPCResponse;
import rpc8.server.registerCenter.ServiceProvider;


import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;

@AllArgsConstructor
public class NettyRPCServerHandler extends SimpleChannelInboundHandler<Object> {
    private ServiceProvider serviceProvider;
    private static final Logger logger = LoggerFactory.getLogger(NettyRPCServerHandler.class);

    @Override
    protected void channelRead0(ChannelHandlerContext ctx, Object msg) throws Exception {
        // 更新最后接收时间
        ServerHeartbeatHandler heartbeatHandler = ctx.pipeline().get(ServerHeartbeatHandler.class);

        if (msg instanceof RPCRequest) {
            // 处理RPC请求
            RPCRequest rpcRequest = (RPCRequest) msg;
            logger.debug("收到客户端{}的RPC请求: {}.{}",
                    ctx.channel().remoteAddress(), rpcRequest.getInterfaceName(), rpcRequest.getMethodName());

            RPCResponse response = getResponse(rpcRequest);
            ctx.writeAndFlush(response);

        } else if (msg instanceof RPCHeartbeat) {
            // 处理心跳包
            RPCHeartbeat heartbeat = (RPCHeartbeat) msg;
            System.out.println("收到客户端{}心跳: {}");

            // 判断是客户端发送的心跳还是对服务端心跳检测的回复
            if ("ping".equals(heartbeat.getContent())) {
                // 客户端发送的心跳，回复 pong
                RPCHeartbeat response = new RPCHeartbeat("pong");
                ctx.writeAndFlush(response);
            } else if ("server-pong".equals(heartbeat.getContent())) {
                // 客户端对服务端心跳检测的回复
                if (heartbeatHandler != null) {
                    heartbeatHandler.onHeartbeatResponse();
                }
            } else {
                // 其他类型的心跳，统一回复 pong
                RPCHeartbeat response = new RPCHeartbeat("pong");
                ctx.writeAndFlush(response);
            }

        } else {
            logger.warn("收到未知类型消息: {} - 客户端: {}",
                    msg.getClass().getName(), ctx.channel().remoteAddress());
        }
    }

    @Override
    public void exceptionCaught(ChannelHandlerContext ctx, Throwable cause) throws Exception {
        logger.error("NettyRPCServerHandler异常 - 客户端: {}", ctx.channel().remoteAddress(), cause);
        ctx.close();
    }

    public RPCResponse getResponse(RPCRequest request) {
        Object invoke = null;
        try {
            Object service = serviceProvider.getService(request.getInterfaceName());
            Method method = service.getClass().getMethod(request.getMethodName(), request.getParamsTypes());
            invoke = method.invoke(service, request.getParams());
            logger.debug("方法执行结果: {}", invoke);
            return RPCResponse.success(invoke, request.getRequestId());
        } catch (NoSuchMethodException | IllegalAccessException | InvocationTargetException e) {
            logger.error("方法执行错误", e);
            return RPCResponse.fail();
        }
    }
}