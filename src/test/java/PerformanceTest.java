package rpc2;

import org.databene.contiperf.PerfTest;
import org.databene.contiperf.Required;
import org.databene.contiperf.junit.ContiPerfRule;
import org.junit.BeforeClass;
import org.junit.Rule;
import org.junit.Test;
import rpc2.entity.User;
import rpc2.service.IUserService;
import rpc2.InvocationHandler.ClientProxy;

public class PerformanceTest {

    @Rule
    public ContiPerfRule rule = new ContiPerfRule();


    @BeforeClass
    public static void setup() {
        System.setProperty("contiperf.reportdir", "./contiperf-reports");
    }

    @Test
    @PerfTest(threads = 10000, invocations = 10000)
    @Required(max = 1000000, average = 300000)
    public void testThreadPoolServer() {
        ClientProxy proxy = new ClientProxy("127.0.0.1", 6688); // 使用线程池端口
        IUserService userService = proxy.getProxy(IUserService.class);
        User user = userService.getUserByUserId(100);
    }

    @Test
    @PerfTest(threads = 1000, invocations = 1000)
    @Required(max = 10000, average = 3000)
    public void testNoThreadPoolServer() {
        ClientProxy proxy = new ClientProxy("127.0.0.1", 6689); // 不使用线程池端口
        IUserService userService = proxy.getProxy(IUserService.class);
        User user = userService.getUserByUserId(100);
    }
}
