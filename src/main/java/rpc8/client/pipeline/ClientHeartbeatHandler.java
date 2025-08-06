package rpc8.client.pipeline;

import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelInboundHandlerAdapter;
import io.netty.handler.timeout.IdleState;
import io.netty.handler.timeout.IdleStateEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import rpc8.pojo.RPCHeartbeat;

import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;

public class ClientHeartbeatHandler extends ChannelInboundHandlerAdapter {
    private static final Logger logger = LoggerFactory.getLogger(ClientHeartbeatHandler.class);

    private int retryCount = 0;
    private final int maxRetry = 3;
    private ScheduledFuture<?> timeoutFuture;
    private volatile boolean waitingForAck = false;
    private final int heartbeatTimeoutSeconds = 10; // 心跳超时时间

    @Override
    public void userEventTriggered(ChannelHandlerContext ctx, Object evt) throws Exception {
        // 使用 INFO 级别便于调试
        logger.info("=== 客户端收到事件: {} ===", evt);

        if (evt instanceof IdleStateEvent) {
            IdleStateEvent event = (IdleStateEvent) evt;
            if (event.state() == IdleState.WRITER_IDLE) {
                // 写空闲时发送心跳
                System.out.println("=== 写空闲触发，发送心跳 ===");
                sendHeartbeat(ctx);
            } else {
                System.out.println("=== 读空闲事件: {} ==="+event.state());
            }
        } else {
            logger.info("=== 非IdleStateEvent事件: {} ===", evt.getClass().getSimpleName());
        }
        super.userEventTriggered(ctx, evt);
    }

    private void sendHeartbeat(ChannelHandlerContext ctx) {
        if (waitingForAck) {
            // 上次心跳还未回复，不重复发送
            logger.info("=== 上次心跳未收到回复，跳过本次发送 ===");
            return;
        }

        System.out.println("=== 发送心跳到服务端 ===");
        ctx.writeAndFlush(new RPCHeartbeat("ping")).addListener(future -> {
            if (future.isSuccess()) {
                System.out.println("=== 心跳发送成功，等待回复 ===");

                waitingForAck = true;
                scheduleTimeout(ctx);
            } else {
                logger.error("=== 心跳发送失败，关闭连接 ===");
                ctx.close();
            }
        });
    }

    private void scheduleTimeout(ChannelHandlerContext ctx) {
        if (timeoutFuture != null) {
            timeoutFuture.cancel(false);
        }

        logger.info("=== 设置心跳超时检测: {}秒 ===", heartbeatTimeoutSeconds);
        timeoutFuture = ctx.executor().schedule(() -> {
            if (waitingForAck) {
                retryCount++;
                logger.info("=== 心跳超时，重试次数: {}/{} ===", retryCount, maxRetry);

                if (retryCount > maxRetry) {
                    logger.error("=== 心跳超时超过最大重试次数，关闭连接 ===");
                    ctx.close();
                } else {
                    // 重置等待状态，准备重试
                    waitingForAck = false;
                    sendHeartbeat(ctx);
                }
            }
        }, heartbeatTimeoutSeconds, TimeUnit.SECONDS);
    }

    // 这个方法应该被 NettyClientHandler 调用
    public void onHeartbeatResponse() {
        System.out.println("=== 收到心跳回复，重置心跳状态 ===");
        retryCount = 0;
        waitingForAck = false;
        if (timeoutFuture != null) {
            timeoutFuture.cancel(false);
            timeoutFuture = null;
        }
    }

    @Override
    public void channelActive(ChannelHandlerContext ctx) throws Exception {
        logger.info("=== 客户端连接已激活: {} ===", ctx.channel().remoteAddress());
        super.channelActive(ctx);
    }

    @Override
    public void channelInactive(ChannelHandlerContext ctx) throws Exception {
        logger.info("=== 客户端连接已断开: {} ===", ctx.channel().remoteAddress());
        // 连接断开时清理资源
        if (timeoutFuture != null) {
            timeoutFuture.cancel(false);
            timeoutFuture = null;
        }
        super.channelInactive(ctx);
    }

    @Override
    public void exceptionCaught(ChannelHandlerContext ctx, Throwable cause) throws Exception {
        logger.error("=== ClientHeartbeatHandler异常 ===", cause);
        if (timeoutFuture != null) {
            timeoutFuture.cancel(false);
            timeoutFuture = null;
        }
        ctx.close();
    }
}