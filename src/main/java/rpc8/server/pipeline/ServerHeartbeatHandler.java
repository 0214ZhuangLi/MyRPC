package rpc8.server.pipeline;

import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelInboundHandlerAdapter;
import io.netty.handler.timeout.IdleState;
import io.netty.handler.timeout.IdleStateEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import rpc8.pojo.RPCHeartbeat;


import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;

public class ServerHeartbeatHandler extends ChannelInboundHandlerAdapter {
    private static final Logger logger = LoggerFactory.getLogger(ServerHeartbeatHandler.class);

    private int retryCount = 0;
    private final int maxRetry = 3;
    private ScheduledFuture<?> timeoutFuture;
    private volatile boolean waitingForAck = false;
    private final int heartbeatTimeoutSeconds = 10; // 心跳超时时间

    @Override
    public void userEventTriggered(ChannelHandlerContext ctx, Object evt) throws Exception {
        logger.info("=== 服务端收到事件: {} - 客户端: {} ===", evt, ctx.channel().remoteAddress());

        if (evt instanceof IdleStateEvent) {
            IdleStateEvent idleStateEvent = (IdleStateEvent) evt;

            if (idleStateEvent.state() == IdleState.READER_IDLE) {
                // 读空闲 - 长时间没有收到客户端数据，主动发送心跳检测
                System.out.println("=== 读空闲触发，向客户端发送心跳检测: " + ctx.channel().remoteAddress());
                sendHeartbeatCheck(ctx);
            }
        }
        super.userEventTriggered(ctx, evt);
    }

    private void sendHeartbeatCheck(ChannelHandlerContext ctx) {
        if (waitingForAck) {
            // 上次心跳检测还未回复，不重复发送
            System.out.println("=== 上次心跳检测未收到回复，跳过本次发送 - 客户端: " + ctx.channel().remoteAddress());
            return;
        }

        System.out.println("=== 发送心跳检测到客户端: " + ctx.channel().remoteAddress());
        ctx.writeAndFlush(new RPCHeartbeat("server-ping")).addListener(future -> {
            if (future.isSuccess()) {
                System.out.println("=== 心跳检测发送成功，等待回复 - 客户端: " + ctx.channel().remoteAddress());
                waitingForAck = true;
                scheduleTimeout(ctx);
            } else {
                System.out.println("=== 心跳检测发送失败，关闭连接 - 客户端: " + ctx.channel().remoteAddress());
                ctx.close();
            }
        });
    }

    private void scheduleTimeout(ChannelHandlerContext ctx) {
        if (timeoutFuture != null) {
            timeoutFuture.cancel(false);
        }

        System.out.println("=== 设置心跳检测超时检测: " + heartbeatTimeoutSeconds + "秒 - 客户端: " + ctx.channel().remoteAddress());
        timeoutFuture = ctx.executor().schedule(() -> {
            if (waitingForAck) {
                retryCount++;
                System.out.println("=== 心跳检测超时，重试次数: " + retryCount + "/" + maxRetry + " - 客户端: " + ctx.channel().remoteAddress());

                if (retryCount >= maxRetry) {
                    System.out.println("=== 超过最大重试次数，关闭连接 - 客户端: " + ctx.channel().remoteAddress());
                    ctx.close();
                } else {
                    waitingForAck = false;
                    sendHeartbeatCheck(ctx);
                }
            }
        }, heartbeatTimeoutSeconds, TimeUnit.SECONDS);
    }

    // 这个方法应该被 NettyRPCServerHandler 调用
    public void onHeartbeatResponse() {
        System.out.println("=== 收到心跳检测回复，重置心跳状态 ===");
        retryCount = 0;
        waitingForAck = false;
        if (timeoutFuture != null) {
            timeoutFuture.cancel(false);
            timeoutFuture = null;
        }
    }

    @Override
    public void channelActive(ChannelHandlerContext ctx) throws Exception {
        logger.info("=== 服务端连接已激活: {} ===", ctx.channel().remoteAddress());
        super.channelActive(ctx);
    }

    @Override
    public void channelInactive(ChannelHandlerContext ctx) throws Exception {
        logger.info("=== 服务端连接已断开: {} ===", ctx.channel().remoteAddress());
        // 连接断开时清理资源
        if (timeoutFuture != null) {
            timeoutFuture.cancel(false);
            timeoutFuture = null;
        }
        super.channelInactive(ctx);
    }

    @Override
    public void exceptionCaught(ChannelHandlerContext ctx, Throwable cause) throws Exception {
        logger.error("=== ServerHeartbeatHandler异常 - 客户端: {} ===", ctx.channel().remoteAddress(), cause);
        if (timeoutFuture != null) {
            timeoutFuture.cancel(false);
            timeoutFuture = null;
        }
        ctx.close();
    }
}