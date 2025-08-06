package rpc8.server.registerCenter;

import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import com.google.common.cache.CacheLoader;
import com.google.common.cache.LoadingCache;
import org.apache.curator.RetryPolicy;
import org.apache.curator.framework.CuratorFramework;
import org.apache.curator.framework.CuratorFrameworkFactory;
import org.apache.curator.framework.api.CuratorWatcher;
import org.apache.curator.retry.ExponentialBackoffRetry;
import org.apache.zookeeper.CreateMode;
import org.apache.zookeeper.WatchedEvent;
import rpc7.balance.RandomLoadBalance;

import java.net.InetSocketAddress;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;

public class ZkServiceRegister implements ServiceRegister {
    private CuratorFramework client;
    private static final String ROOT_PATH = "MyRPC";
    private RandomLoadBalance randomLoadBalance = new RandomLoadBalance();

    // 使用Guava Cache替换ConcurrentHashMap
    private final LoadingCache<String, List<String>> serviceCache;
    private final ConcurrentHashMap<String, Object> locks = new ConcurrentHashMap<>();

    public ZkServiceRegister(){
        RetryPolicy policy = new ExponentialBackoffRetry(1000,3);
        this.client = CuratorFrameworkFactory.builder().connectString("127.0.0.1:2181")
                .sessionTimeoutMs(40000).retryPolicy(policy).namespace(ROOT_PATH).build();
        this.client.start();

        // 初始化Guava Cache
        this.serviceCache = CacheBuilder.newBuilder()
                .maximumSize(1000)  // 最大缓存1000个服务
                .expireAfterWrite(30, TimeUnit.SECONDS)  // 写入后30秒过期
                .expireAfterAccess(10, TimeUnit.SECONDS)  // 最后访问后10秒过期
                .refreshAfterWrite(5, TimeUnit.SECONDS)   // 写入后5秒刷新
                .build(new CacheLoader<String, List<String>>() {
                    @Override
                    public List<String> load(String serviceName) throws Exception {
                        // 从ZooKeeper加载服务列表
                        List<String> addressList = client.getChildren().forPath("/" + serviceName);
                        // 同时注册监听器
                        client.getChildren().usingWatcher(new ServiceWatcher(serviceName)).forPath("/" + serviceName);
                        return addressList;
                    }
                });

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

    class ServiceWatcher implements CuratorWatcher {
        private final String serviceName;

        public ServiceWatcher(String serviceName) {
            this.serviceName = serviceName;
        }

        @Override
        public void process(WatchedEvent event) throws Exception {
                    // 获取最新的服务列表
            List<String> updatedList = client.getChildren().forPath("/" + serviceName);
            // 更新缓存
            serviceCache.put(serviceName, updatedList);

            // 重新注册监听器
            client.getChildren().usingWatcher(new ServiceWatcher(serviceName)).forPath("/" + serviceName);
        }
    }

    @Override
    public InetSocketAddress serviceDiscovery(String serviceName) {
        List<String> addressList = null;

        try {
            // 尝试从缓存获取，如果不存在会自动加载
            addressList = serviceCache.get(serviceName);
        } catch (ExecutionException e) {
            // 如果从缓存加载失败，使用双重检查锁定模式手动加载
            synchronized (locks.computeIfAbsent(serviceName, key -> new Object())) {
                try {
                    // 再次尝试从缓存获取
                    addressList = serviceCache.getIfPresent(serviceName);
                    if (addressList == null) {
                        // 手动从ZooKeeper加载
                        addressList = client.getChildren().forPath("/" + serviceName);
                        serviceCache.put(serviceName, addressList);
                        // 注册监听器
                        client.getChildren().usingWatcher(new ServiceWatcher(serviceName)).forPath("/" + serviceName);
                    }
                } catch (Exception ex) {
                    ex.printStackTrace();
                    return null;
                }
            }
        }

        if (addressList == null || addressList.isEmpty()) {
            return null;
        }

        String selectedAddress = randomLoadBalance.balance(addressList);
        return parseAddress(selectedAddress);
    }

    /**
     * 手动刷新指定服务的缓存
     * @param serviceName 服务名称
     */
    public void refreshServiceCache(String serviceName) {
        serviceCache.refresh(serviceName);
    }

    /**
     * 手动清除指定服务的缓存
     * @param serviceName 服务名称
     */
    public void invalidateServiceCache(String serviceName) {
        serviceCache.invalidate(serviceName);
    }

    /**
     * 清除所有缓存
     */
    public void clearAllCache() {
        serviceCache.invalidateAll();
    }

    /**
     * 获取缓存统计信息
     */
    public void printCacheStats() {
        System.out.println("缓存统计信息: " + serviceCache.stats());
    }

    private String getServiceAddress(InetSocketAddress serverAddress){
        return serverAddress.getHostName()+":"+serverAddress.getPort();
    }

    private InetSocketAddress parseAddress(String address){
        String[] result = address.split(":");
        return new InetSocketAddress(result[0],Integer.parseInt(result[1]));
    }
}