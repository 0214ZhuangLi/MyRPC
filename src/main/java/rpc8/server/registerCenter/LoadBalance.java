package rpc8.server.registerCenter;

import java.util.List;

public interface LoadBalance {
    String balance(List<String> addressList);
}
