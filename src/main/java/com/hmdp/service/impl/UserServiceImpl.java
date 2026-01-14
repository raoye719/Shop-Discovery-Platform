package com.hmdp.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.bean.copier.CopyOptions;
import cn.hutool.core.util.RandomUtil;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.hmdp.dto.LoginFormDTO;
import com.hmdp.dto.Result;
import com.hmdp.dto.UserDTO;
import com.hmdp.entity.User;
import com.hmdp.mapper.UserMapper;
import com.hmdp.service.IUserService;
import com.hmdp.utils.RegexUtils;
import com.hmdp.utils.UserHolder;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.data.redis.connection.BitFieldSubCommands;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import javax.servlet.http.HttpSession;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.TimeUnit;

import static com.hmdp.utils.RedisConstants.*;

/**
 * <p>
 * 服务实现类
 * </p>
 *
 * @author 虎哥
 * @since 2021-12-22
 */
@Service
@Slf4j
public class UserServiceImpl extends ServiceImpl<UserMapper, User> implements IUserService {


    @Resource
    // resource先查名字，autowired先查类型
    private StringRedisTemplate stringRedisTemplate;

    /**
     * 发送手机验证码
     * @param phone
     * @param session
     * @return
     */
    @Override
    public Result sendCode(String phone, HttpSession session) {
        // 1.校验手机号
        if(RegexUtils.isPhoneInvalid(phone)){
            // 2.如果不符合，返回校验信息
            return Result.fail("手机号格式错误");
        }

        // 3. 符合，生成校验码
        String code = RandomUtil.randomNumbers(6);

        // 4.保存验证码到session
      //  session.setAttribute("code", code);
        // 保存到redis
        stringRedisTemplate.opsForValue().set(LOGIN_CODE_KEY + phone, code, LOGIN_CODE_TTL, TimeUnit.MINUTES);



        // 5.发送验证码
        log.info("发送短信验证码成功，验证码；{}",code);
        // 6.返回ok
        return Result.ok(code);
    }

    public int i = 0;

    /**
     * 登录功能
     * @param loginForm
     * @param session
     * @return
     */
    @Override
    public Result login(LoginFormDTO loginForm, HttpSession session) {
        // 1.校验手机号
        String phone = loginForm.getPhone();
        if(RegexUtils.isPhoneInvalid(phone)){
            return Result.fail("手机号格式错误");
        }
//        Object cacheCode = session.getAttribute("code");
//        String code = loginForm.getCode();
        // 2.校验验证码 从redis获取验证码并校验
//        String cacheCode = stringRedisTemplate.opsForValue().get(LOGIN_CODE_KEY + phone);
//        String code = loginForm.getCode();
//        if(cacheCode == null || !cacheCode.toString().equals(code)){
//            // 3.不一致，报错
//            return Result.fail("验证码错误");
//        }
        // 4. 一致，根据手机号查询用户
        // 继承于Usermapper和User,query相当于是select * from tb_user, eq就算where查询条件， one代表着查一个
        User user = query().eq("phone", phone).one();

        // 5.判断用户是否存在
        if(user == null){
            // 6.用户不存在， 创建新用户
            user = createUserWithPhone(phone);
        }


        // 7.用户存在，保存用户
        //TODO 改为脱敏信息
        //session.setAttribute("user", BeanUtil.copyProperties(user, UserDTO.class));
        // 保存用户信息到redis中
        // 7.1 随机生成token, 作为登录令牌
        String token = UUID.randomUUID().toString();

        // 7.2将User对象存储到Hash存储
        // 将long类型转换成string类型
        UserDTO userDTO = BeanUtil.copyProperties(user, UserDTO.class);
        Map<String, Object> userMap = BeanUtil.beanToMap(userDTO, new HashMap<>(),
                CopyOptions.create()
                        .setIgnoreNullValue(true).setFieldValueEditor((fieldName, fieldValue)->fieldValue.toString()));

        // 7.3 存储
        String tokenKey= LOGIN_USER_KEY + token;

        stringRedisTemplate.opsForHash().putAll(tokenKey, userMap);

        // 7.4 设置token有效期
        stringRedisTemplate.expire(tokenKey, LOGIN_USER_TTL, TimeUnit.MINUTES);

        System.out.println(i++);

        return Result.ok(token);
    }

    @Override
    public User createUserWithPhone(String phone) {
        // 1.创建用户
        User user = new User();
        user.setNickName("user_"+RandomUtil.randomNumbers(6));
        user.setPhone(phone);
        user.setCreateTime(LocalDateTime.now());
        user.setUpdateTime(LocalDateTime.now());
        // 继承了UserMapper,User
        save(user);
        return user;
    }

    /**
     * 签到功能
     * @return
     */
    @Override
    public Result sign() {
        // 获取当前登录用户
        Long userId = UserHolder.getUser().getId();
        // 获取日期
        LocalDateTime now = LocalDateTime.now();
        // 拼接key
        String keySuffix = now.format(DateTimeFormatter.ofPattern(":yyyyMM"));
        String key = USER_SIGN_KEY + userId + keySuffix;
        // 获取今天是本月的第几天
        int dayOfMonth = now.getDayOfMonth();
        // 写入redis
        stringRedisTemplate.opsForValue().setBit(key, dayOfMonth - 1, true);

        return Result.ok();
    }

    /**
     * 统计连续签到
     * @return
     */
    @Override
    public Result signCount() {
        // 获取当前登录用户
        Long userId = UserHolder.getUser().getId();
        // 获取日期
        LocalDateTime now = LocalDateTime.now();
        // 拼接key
        String keySuffix = now.format(DateTimeFormatter.ofPattern(":yyyyMM"));
        String key = USER_SIGN_KEY + userId + keySuffix;
        // 获取今天是本月的第几天
        int dayOfMonth = now.getDayOfMonth();
        // 获取本月截至的所有签到记录，返回一个十进制数字
        List<Long> result = stringRedisTemplate.opsForValue().bitField(
                key,
                BitFieldSubCommands.create()
                        .get(BitFieldSubCommands.BitFieldType.unsigned(dayOfMonth)).valueAt(0)
        );

        if (result == null || result.isEmpty()){
            // 没有返回任何签到结果
            return Result.ok(0);
        }

        Long num = result.get(0);

        if (num == null || num == 0){
            return Result.ok(0);
        }

        // 循环遍历
        int count = 0;
        while (true){
            // 数字与1做位运算，得到最后一个bit位
            if((num & 1) == 0){
                // 如果是0，返回
                break;
            }else {
                count++;
            }
            // 为什么选择右移？高位在前，低位在后
            num = num >>> 1;
        }

        return Result.ok(count);
    }
}
