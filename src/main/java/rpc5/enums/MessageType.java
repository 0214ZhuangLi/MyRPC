package rpc5.enums;

public enum MessageType {
    REQUEST((short) 0),
    RESPONSE((short) 1);

    private final short code;

    MessageType(short code) {  // ← 这就是构造方法
        this.code = code;
    }

    public short getCode() {
        return code;
    }
}
