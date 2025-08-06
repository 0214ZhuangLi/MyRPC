package rpc7.Client.impl;

import lombok.AllArgsConstructor;
import rpc7.Client.IRPCClient;
import rpc7.entity.RPCRequest;
import rpc7.entity.RPCResponse;
import rpc7.zookeeper.ServiceRegister;
import rpc7.zookeeper.ZkServiceRegister;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.InetSocketAddress;
import java.net.Socket;


@AllArgsConstructor
public class SimpleClient implements IRPCClient {
    private String host;
    private int port;
    private ServiceRegister serviceRegister;
    public SimpleClient(){
        this.serviceRegister = new ZkServiceRegister();
    }


    @Override
    public RPCResponse sendRequest(RPCRequest request) {
        InetSocketAddress address = serviceRegister.serviceDiscovery(request.getInterfaceName());
        host = address.getHostName();
        port = address.getPort();


        try {
            // 发起一次Socket连接请求
            Socket socket = new Socket(host, port);

            ObjectOutputStream objectOutputStream = new ObjectOutputStream(socket.getOutputStream());
            ObjectInputStream objectInputStream = new ObjectInputStream(socket.getInputStream());

            System.out.println(request);
            objectOutputStream.writeObject(request);
            objectOutputStream.flush();

            RPCResponse response = (RPCResponse) objectInputStream.readObject();

            //System.out.println(response.getData());
            return response;
        } catch (IOException | ClassNotFoundException e) {
            System.out.println();
            return null;
        }
    }
}
