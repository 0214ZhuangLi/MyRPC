package rpc5.utils;

import io.netty.buffer.ByteBuf;
import io.netty.channel.ChannelHandlerContext;
import io.netty.handler.codec.MessageToByteEncoder;
import lombok.AllArgsConstructor;
import rpc5.entity.RPCRequest;
import rpc5.entity.RPCResponse;
import rpc5.enums.MessageType;

@AllArgsConstructor
public class MyEncode extends MessageToByteEncoder {
    private Serializer serializer;
    @Override
    protected void encode(ChannelHandlerContext channelHandlerContext, Object msg, ByteBuf out) throws Exception {
        System.out.println(msg.getClass());

        if(msg instanceof RPCRequest){
            out.writeShort(MessageType.REQUEST.getCode());
        }else if(msg instanceof RPCResponse){
            out.writeShort(MessageType.RESPONSE.getCode());
        }

        out.writeShort(serializer.getType());

        byte[] serialize = serializer.serialize(msg);

        out.writeInt(serialize.length);
        out.writeBytes(serialize);
    }
}