package com.hmdp;

import com.hmdp.entity.Shop;
import com.hmdp.service.ISeckillVoucherService;
import com.hmdp.service.IShopService;
import com.hmdp.service.impl.ShopServiceImpl;

import com.hmdp.utils.CacheClient;
import com.hmdp.utils.RedisIdWorker;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.geo.Point;
import org.springframework.data.redis.connection.RedisGeoCommands;
import org.springframework.data.redis.core.StringRedisTemplate;

import javax.annotation.Resource;
import javax.sql.DataSource;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collector;
import java.util.stream.Collectors;

import static com.hmdp.utils.RedisConstants.CACHE_SHOP_KEY;

@SpringBootTest
public class HmDianPingApplicationTests {

//    @Resource
//    private ShopService shopService;

    @Resource
    private CacheClient cacheClient;

    @Resource
    private RedisIdWorker redisIdWorker;

    private ExecutorService executorService = Executors.newFixedThreadPool(600);

//    @Test
//    public void testSaveShop() throws Exception {
//        shopService.saveShop2Redis(1L, 10L);
//       // Shop shop = shopService.getById(1L);
//        //cacheClient.setWithLogicalExpire(CACHE_SHOP_KEY + 1L, shop, 10L, TimeUnit.SECONDS);
//    }

    @Test
    public void testIdWorker() throws Exception {

        CountDownLatch countDownLatch = new CountDownLatch(500);


        Runnable task = () -> {
            for(int i = 0 ; i < 100 ; i++){
                long id = redisIdWorker.nextId("order");
                System.out.println("id = " + id);
            }
            countDownLatch.countDown();
        };
        long beginTimestamp = System.currentTimeMillis();
        for(int i = 0 ; i < 500 ; i++){
            executorService.execute(task);
        }
        countDownLatch.await();
        long endTimestamp = System.currentTimeMillis();
        System.out.println("end=" + (endTimestamp - beginTimestamp));
    }

    @Autowired
    private DataSource dataSource;

    @Test
    public void checkConnection() throws SQLException {
        try (Connection conn = dataSource.getConnection()) {
            System.out.println("实际连接的数据库: " + conn.getMetaData().getURL());
        }
    }


    @Resource
    private ISeckillVoucherService seckillVoucherService;


    @Test
    public void testCache() throws SQLException {
        seckillVoucherService.query().list().forEach(System.out::println);
    }


    @Resource
    private IShopService shopService;

    @Resource
    private StringRedisTemplate stringRedisTemplate;

    @Test
    void loadShopData(){
        // 1.查询店铺信息
        List<Shop> list = shopService.list();
        // 2. 把店铺分组，按照typeId分组， id一致的放到一个集合当中
        Map<Long, List<Shop>> map = list.stream().collect(Collectors.groupingBy(Shop::getTypeId));
        // 3. 分组写入redis
        for (Map.Entry<Long, List<Shop>> entry : map.entrySet()) {
            // 3.1 获取类型id
            Long typeId = entry.getKey();
            String key = "shop:geo" + typeId;
            // 3.2 获取同类型的店铺集合
            List<Shop> value = entry.getValue();
            List<RedisGeoCommands.GeoLocation<String>> locations = new ArrayList<>(value.size());
            // 3.3 写入redis GEOADD key 纬度 经度 member
            for (Shop shop : value) {
                locations.add(new RedisGeoCommands.GeoLocation<>(
                        shop.getId().toString(),
                        new Point(shop.getX(), shop.getY())
                ));
            }
            stringRedisTemplate.opsForGeo().add(key, locations);
        }

    }



    @Test
    void testHyperLogLog(){
        String[] values = new String[1000];
        int j = 0;
        for(int i = 0 ; i < 1000000 ; i++){
            j = i % 1000;
            values[j] = "user_" + i;
            if (j == 999){
                // 发宋到redisa
                stringRedisTemplate.opsForHyperLogLog().add("hl2", values);
            }
        }
        // 统计数量
        Long count = stringRedisTemplate.opsForHyperLogLog().size("hl2");
        System.out.println("count = " + count);
    }


}
