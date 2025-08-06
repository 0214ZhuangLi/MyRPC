package rpc7.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class RPCResponse implements Serializable {
    private String requestId; // 加上这一行
    private int code;
    private String message;

    private Object data;
    private Class<?> dataType;


    public static RPCResponse success(Object data,String requestId){
        return RPCResponse.builder().code(200).data(data).requestId(requestId).build();
    }
    public static RPCResponse fail(){
        return RPCResponse.builder().code(500).message("服务器发生错误！").build();
    }

}
