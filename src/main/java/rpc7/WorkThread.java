package rpc7;

import lombok.AllArgsConstructor;
import rpc7.entity.RPCRequest;
import rpc7.entity.RPCResponse;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.net.Socket;

@AllArgsConstructor
public class WorkThread implements Runnable{
    private Socket socket;
    private ServiceProvider serviceProvide;
    @Override
    public void run() {
        try {
            ObjectOutputStream oos = new ObjectOutputStream(socket.getOutputStream());
            ObjectInputStream ois = new ObjectInputStream(socket.getInputStream());
            RPCRequest request= (RPCRequest) ois.readObject();
            System.out.println("服务端接收到消息:"+request);
            RPCResponse response= getResponse(request);
            oos.writeObject(response);
            System.out.println("服务端发送消息:"+response);
            oos.flush();
        } catch (IOException | ClassNotFoundException e) {
            e.printStackTrace();
            System.out.println("从IO中读取数据错误");
        }
    }


    public RPCResponse getResponse(RPCRequest request){
        Object invoke = null;
        try {
            Object service = serviceProvide.getService(request.getInterfaceName());
            Method method = service.getClass().getMethod(request.getMethodName(), request.getParamsTypes());
            invoke = method.invoke(service, request.getParams());
            return RPCResponse.success(invoke,request.getRequestId());
        } catch (NoSuchMethodException | IllegalAccessException | InvocationTargetException e) {
            e.printStackTrace();
            System.out.println("方法执行错误");
            return RPCResponse.fail();
        }

    }
}
