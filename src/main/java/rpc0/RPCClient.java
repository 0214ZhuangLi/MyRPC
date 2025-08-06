package rpc0;

import rpc0.entity.User;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.Socket;
import java.util.Random;

public class RPCClient {
    public static void main(String[] args) {
        try {
            Socket socket = new Socket("127.0.0.1",6688);
            Random random = new Random();
            ObjectOutputStream oos = new ObjectOutputStream(socket.getOutputStream());
            ObjectInputStream ois = new ObjectInputStream(socket.getInputStream());
            oos.writeInt(random.nextInt());
            oos.flush();
            //阻塞客户端线程等待读取服务端响应的数据
            User user = (User) ois.readObject();
            System.out.println("客户端得到数据："+user);

        } catch (IOException  | ClassNotFoundException e) {
            throw new RuntimeException(e);
        }
    }
}
