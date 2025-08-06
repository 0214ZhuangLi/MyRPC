package rpc8.pojo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class RPCRequest implements Serializable {
    private String requestId;
    private String interfaceName;

    private String methodName;

    private Object[] params;

    private Class<?>[] paramsTypes;
}
