package com.hmdp.service.impl;

import cn.hutool.json.JSONUtil;
import com.hmdp.dto.Result;
import com.hmdp.entity.ShopType;
import com.hmdp.mapper.ShopTypeMapper;
import com.hmdp.service.IShopTypeService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;

import java.util.List;

import static com.hmdp.utils.RedisConstants.TYPE_SHOP_KEY;

/**
 * <p>
 *  服务实现类
 * </p>
 *
 * @author 虎哥
 * @since 2021-12-22
 */
@Service
public class ShopTypeServiceImpl extends ServiceImpl<ShopTypeMapper, ShopType> implements IShopTypeService {

    @Resource
    private StringRedisTemplate stringRedisTemplate;

    /**
     * 查看店铺类型
     * @return
     */
    @Override
    public Result queryTypeList() {
        // 判断缓存中是否有这个数据
        String JsonShoptype = stringRedisTemplate.opsForValue().get(TYPE_SHOP_KEY);
        if(JsonShoptype != null){
            // 存在,直接返回
            List<ShopType> shopTypeList = JSONUtil.toList(JsonShoptype, ShopType.class);
            return Result.ok(shopTypeList);
        }

        // 如果不存在，则查询数据库
        List<ShopType> typeList = query().orderByAsc("sort").list();

        if(typeList == null){
            return Result.fail("商铺类型不存在");
        }

        // 存在，写入redis中
        stringRedisTemplate.opsForValue().set(TYPE_SHOP_KEY, JSONUtil.toJsonStr(typeList));

        return Result.ok(typeList);


    }
}
