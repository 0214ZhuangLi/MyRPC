package rpc7.balance;

import java.util.List;

public interface LoadBalance {
    String balance(List<String> addressList);
}
