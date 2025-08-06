package rpc8.client.pipeline;

import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.SimpleChannelInboundHandler;
import lombok.AllArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import rpc8.client.UnprocessedRequests;
import rpc8.pojo.RPCHeartbeat;
import rpc8.pojo.RPCResponse;

@AllArgsConstructor
public class NettyClientHandler extends SimpleChannelInboundHandler<Object> {

    private static final Logger logger = LoggerFactory.getLogger(NettyClientHandler.class);

    @Override
    protected void channelRead0(ChannelHandlerContext ctx, Object msg) throws Exception {
        if (msg instanceof RPCResponse) {
            // 处理RPC响应
            RPCResponse response = (RPCResponse) msg;
            String requestId = response.getRequestId();
            UnprocessedRequests.complete(requestId, response);
        } else if (msg instanceof RPCHeartbeat) {
            // 处理心跳消息
            RPCHeartbeat heartbeat = (RPCHeartbeat) msg;
            logger.debug("收到服务端心跳: {}", heartbeat.getContent());

            if ("pong".equals(heartbeat.getContent())) {
                // 这是对客户端心跳的回复
                System.out.println("收到服务端心跳回复");
                ClientHeartbeatHandler heartbeatHandler = ctx.pipeline().get(ClientHeartbeatHandler.class);
                if (heartbeatHandler != null) {
                    heartbeatHandler.onHeartbeatResponse();
                }
            } else if ("server-ping".equals(heartbeat.getContent())) {
                // 这是服务端发送的心跳检测，需要回复
                System.out.println("收到服务端心跳检测，发送回复");
                ctx.writeAndFlush(new RPCHeartbeat("server-pong"));
            } else {
                // 其他类型的心跳，也当作对客户端心跳的回复处理
                ClientHeartbeatHandler heartbeatHandler = ctx.pipeline().get(ClientHeartbeatHandler.class);
                if (heartbeatHandler != null) {
                    heartbeatHandler.onHeartbeatResponse();
                }
            }
        } else {
            logger.warn("收到未知类型消息: {}", msg.getClass().getName());
        }
    }

    @Override
    public void exceptionCaught(ChannelHandlerContext ctx, Throwable cause) throws Exception {
        logger.error("NettyClientHandler异常", cause);
        ctx.close();
    }
}