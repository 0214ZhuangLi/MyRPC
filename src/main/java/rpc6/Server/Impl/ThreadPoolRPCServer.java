package rpc6.Server.Impl;

import rpc6.Server.IRPCServer;
import rpc6.ServiceProvider;
import rpc6.WorkThread;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

public class ThreadPoolRPCServer implements IRPCServer {
    private ServiceProvider serviceProvide;
    private final ThreadPoolExecutor threadPool;
    public ThreadPoolRPCServer(ServiceProvider serviceProvide, ThreadPoolExecutor threadPool){
        this.serviceProvide=serviceProvide;
        this.threadPool = threadPool;
    }
    public ThreadPoolRPCServer(ServiceProvider serviceProvide){
        this.serviceProvide=serviceProvide;
        this.threadPool = new ThreadPoolExecutor(Runtime.getRuntime().availableProcessors(),1000,60L, TimeUnit.SECONDS,new ArrayBlockingQueue<>(100));
    }
    @Override
    public void start(int port) {
        try {
            ServerSocket serverSocket = new ServerSocket(port);
            System.out.println("服务端启动了");
            while(true){
                Socket socket = serverSocket.accept();
                threadPool.submit(new WorkThread(socket,serviceProvide));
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
