package rpc8.client.ChannelPool;
import io.netty.channel.Channel;
public class ChannelHolder {
    private final boolean persistent;

    private final Channel channel;

    public ChannelHolder(Channel channel,boolean persistent) {
        this.channel = channel;
        this.persistent=persistent;
    }

    public boolean getPersistent(){
        return persistent;
    }
    public Channel getChannel(){
        return channel;
    }

    public boolean isActive(){
        return channel!=null && channel.isActive();
    }

}
