package rpc7.enums;

public enum MessageType {
    REQUEST((short) 0),
    RESPONSE((short) 1),
    HEARTBEAT((short) 2); // 心跳消息类型

    private final short code;

    MessageType(short code) {  // ← 这就是构造方法
        this.code = code;
    }

    public short getCode() {
        return code;
    }
}
