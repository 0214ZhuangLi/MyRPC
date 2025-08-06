package test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

public class sss {
    public static void main(String[] args) {
        List<Thread> list = new ArrayList<>();
        for(int i=0;i<100;i++){
            Thread thread = new Thread(() -> {
                jishuqi.update();
            });
            thread.setName("线程"+i);
            list.add(thread);
        }
        for(int i=0;i<list.size();i++){
            list.get(i).start();
        }

    }
    static class jishuqi{
        static AtomicInteger num = new AtomicInteger();
        public static void update(){
            System.out.println(Thread.currentThread().getName()+num.incrementAndGet());
        }
    }
}
