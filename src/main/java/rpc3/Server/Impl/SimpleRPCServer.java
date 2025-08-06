package rpc3.Server.Impl;

import rpc3.Server.IRPCServer;
import rpc3.ServiceProvider;
import rpc3.WorkThread;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;

public class SimpleRPCServer implements IRPCServer {
    private ServiceProvider serviceProvider;

    public SimpleRPCServer(ServiceProvider serviceProvider) {
        this.serviceProvider = serviceProvider;
    }

    @Override
    public void start(int port) {
        try {
            ServerSocket serverSocket = new ServerSocket(port);
            System.out.println("无线程池服务端启动了");
            while (true) {
                Socket socket = serverSocket.accept();
                // 直接new线程，不使用线程池
                new Thread(new WorkThread(socket, serviceProvider)).start();
            }
        } catch (IOException e) {
            System.out.println("服务器启动失败！");
            e.printStackTrace();
        }
    }

    @Override
    public void stop() {
    }
}
