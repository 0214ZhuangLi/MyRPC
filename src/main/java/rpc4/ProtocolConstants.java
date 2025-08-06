package rpc4;

public class ProtocolConstants {
    // 魔数，用于识别协议
    public static final int MAGIC_NUMBER = 0x12345678;

    // 版本号
    public static final byte VERSION = 1;

    // 协议头部长度：魔数(4) + 版本(1) + 消息类型(2) + 序列化类型(2) + 数据长度(4) = 13字节
    public static final int HEADER_LENGTH = 13;

    // 最大数据长度限制 (1MB)
    public static final int MAX_DATA_LENGTH = 1024 * 1024;
}