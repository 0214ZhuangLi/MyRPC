package rpc5.utils;



//自定义序列化器。
public interface Serializer {
    byte[] serialize(Object obj);

    //将字节数组反序列化成消息，使用Java自带序列化方式的话，字节数组中保留了类信息就不需要messageType了，其它方式需要。
    Object deserialize(byte[] bytes,int messageType);


    int getType();

    static Serializer getSerializerByCode(int code){
        switch (code){
            case 0:
                return new ObjectSerializer();
            case 1:
                return new JsonSerializer();
            default:
                return null;
        }
    }
}
