package rpc8.server.registerCenter;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

public class RoundLoadBalance implements LoadBalance {
    private AtomicInteger choose = new AtomicInteger(-1);

    @Override
    public String balance(List<String> addressList) {
        int index = choose.incrementAndGet() % addressList.size();
        if (index < 0) index += addressList.size(); // 处理负数（极端情况）
        return addressList.get(index);
    }
}