package rpc0;

import rpc0.entity.User;
import rpc0.service.impl.UserServiceImpl;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class RPCServer {
    static ExecutorService executors = Executors.newFixedThreadPool(10);
    public static void main(String[] args) {
        UserServiceImpl userService = new UserServiceImpl();
        try {
            ServerSocket serverSocker = new ServerSocket(6688);
            while(true){
                Socket socket = serverSocker.accept();
                executors.submit(()->{
                    try {
                        ObjectOutputStream oos = new ObjectOutputStream(socket.getOutputStream());
                        ObjectInputStream ois = new ObjectInputStream(socket.getInputStream());
                        Integer id = ois.readInt();
                        User user = userService.getUserByUserId(id);
                        oos.writeObject(user);
                        oos.flush();
                    } catch (IOException e) {
                        System.out.println("从I/O中读取到了错误的值。");
                        throw new RuntimeException(e);
                    }
                });
            }
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }
}
