package rpc4.Server;

import java.util.HashMap;
import java.util.Map;

public class ServiceProvider {
    Map<String,Object> serviceProvide;

    public ServiceProvider(){
        serviceProvide=new HashMap<>();
    }
    public void provideServiceInterface(Object service){

        Class<?>[] interfaces = service.getClass().getInterfaces();
        for(Class<?> clazz : interfaces){
            serviceProvide.put(clazz.getName(),service);
        }
    }

    public Object getService(String interfaceName){
        return serviceProvide.get(interfaceName);
    }
}
