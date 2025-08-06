package rpc1;

import rpc1.entity.RPCRequest;
import rpc1.entity.RPCResponse;
import rpc1.service.impl.UserServiceImpl;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class RPCServer {
    public static void main(String[] args) {
        UserServiceImpl userService = new UserServiceImpl();
        ExecutorService executors = Executors.newFixedThreadPool(10);
        try {
            ServerSocket serverSocket = new ServerSocket(6689);
            System.out.println("服务端启动了！");

            while(true){
                Socket socket = serverSocket.accept();
                executors.submit(()->{
                    try {
                        ObjectOutputStream oos = new ObjectOutputStream(socket.getOutputStream());
                        ObjectInputStream ois = new ObjectInputStream(socket.getInputStream());
                        RPCRequest request = (RPCRequest) ois.readObject();
                        System.out.println("服务端接收到消息:"+request);
                        Method method = userService.getClass().getMethod(request.getMethodName(), request.getParamsTypes());
                        Object invoke = method.invoke(userService, request.getParams());
                        System.out.println("服务端发送消息："+RPCResponse.success(invoke));
                        oos.writeObject(RPCResponse.success(invoke));
                        oos.flush();
                    } catch (IOException | ClassNotFoundException | NoSuchMethodException |InvocationTargetException|IllegalAccessException e) {
                        System.out.println("发生错误！");
                        throw new RuntimeException(e);
                    }
                });
            }

        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }
}
