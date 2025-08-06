package rpc8.server.registerCenter;

import rpc7.zookeeper.ServiceRegister;
import rpc7.zookeeper.ZkServiceRegister;

import java.net.InetSocketAddress;
import java.util.HashMap;
import java.util.Map;

public class ServiceProvider {
    Map<String,Object> serviceProvide;
    ServiceRegister serviceRegister ;
    String host;
    int port;

    public ServiceProvider(String host, int port){
        this.host = host;
        this.port = port;
        serviceProvide=new HashMap<>();
        serviceRegister=new ZkServiceRegister();
    }
    public void provideServiceInterface(Object service){
        String serviceName = service.getClass().getName();
        Class<?>[] interfaces = service.getClass().getInterfaces();
        for(Class<?> clazz : interfaces){
            serviceProvide.put(clazz.getName(),service);
            serviceRegister.register(clazz.getName(), new InetSocketAddress(host,port));
        }
    }

    public Object getService(String interfaceName){
        return serviceProvide.get(interfaceName);
    }
}
