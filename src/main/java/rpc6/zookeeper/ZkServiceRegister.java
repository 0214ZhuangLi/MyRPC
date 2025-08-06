package rpc6.zookeeper;

import org.apache.curator.RetryPolicy;
import org.apache.curator.framework.CuratorFramework;
import org.apache.curator.framework.CuratorFrameworkFactory;
import org.apache.curator.framework.api.CuratorWatcher;
import org.apache.curator.retry.ExponentialBackoffRetry;
import org.apache.zookeeper.CreateMode;
import rpc6.balance.RandomLoadBalance;
import rpc6.balance.RoundLoadBalance;

import java.net.InetSocketAddress;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

public class ZkServiceRegister implements ServiceRegister {
    private CuratorFramework client;
    private static final String ROOT_PATH = "MyRPC";
    private RoundLoadBalance roundLoadBalance = new RoundLoadBalance();
    private final Map<String, List<String>> serviceCache = new ConcurrentHashMap<>();
    private final Map<String,Object> locks = new ConcurrentHashMap<>();

    public ZkServiceRegister(){
        RetryPolicy policy = new ExponentialBackoffRetry(1000,3);
        this.client = CuratorFrameworkFactory.builder().connectString("127.0.0.1:2181")
                .sessionTimeoutMs(40000).retryPolicy(policy).namespace(ROOT_PATH).build();
        this.client.start();
        try {
            this.client.blockUntilConnected(10, TimeUnit.SECONDS); // 阻塞等待最多10秒
            System.out.println("zookeeper 连接成功~！");
        } catch (InterruptedException e) {
            System.out.println("zookeeper 连接失败！");
            Thread.currentThread().interrupt();
        }
    }
    @Override
    public void register(String serviceName, InetSocketAddress serverAddress) {
        try {
            if(client.checkExists().forPath("/"+ serviceName) == null){
                client.create().creatingParentsIfNeeded().withMode(CreateMode.PERSISTENT).forPath("/" + serviceName);
            }
            // 路径地址，一个/代表一个节点
            String path = "/" + serviceName +"/"+ getServiceAddress(serverAddress);
            // 临时节点，服务器下线就删除节点
            client.create().creatingParentsIfNeeded().withMode(CreateMode.EPHEMERAL).forPath(path);
        } catch (Exception e) {
            e.printStackTrace();
            System.out.println("此服务已存在");
        }
    }

    @Override
    public InetSocketAddress serviceDiscovery(String serviceName) {
        List<String> addressList = serviceCache.get(serviceName);
        if (addressList == null || addressList.isEmpty()){
            synchronized (locks.computeIfAbsent(serviceName,key->new Object())){
                addressList  = serviceCache.get(serviceName);
                if(addressList == null || addressList.isEmpty()){
                    try {
                        addressList = client.getChildren().forPath("/" + serviceName);
                        serviceCache.put(serviceName,addressList);
                        client.getChildren().usingWatcher((CuratorWatcher) event ->{
                            List<String> updatedList =client.getChildren().forPath("/"+serviceName);
                            serviceCache.put(serviceName,updatedList);
                        }).forPath("/"+serviceName);
                    } catch (Exception e) {
                        e.printStackTrace();
                    }
                }
            }
        }
        addressList = serviceCache.get(serviceName);
        String string = roundLoadBalance.balance(addressList);
        return parseAddress(string);
    }


    private String getServiceAddress(InetSocketAddress serverAddress){
        return serverAddress.getHostName()+":"+serverAddress.getPort();
    }

    private InetSocketAddress parseAddress(String address){
        String[] result = address.split(":");
        return new InetSocketAddress(result[0],Integer.parseInt(result[1]));
    }
}
