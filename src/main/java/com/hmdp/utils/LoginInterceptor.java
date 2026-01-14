package com.hmdp.utils;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.util.StrUtil;
import com.hmdp.dto.UserDTO;
import com.hmdp.entity.User;
import io.netty.util.internal.StringUtil;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.ModelAndView;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.util.Map;
import java.util.concurrent.TimeUnit;


@Component
// 交给IOC容器去管理，就可以使用注入了
public class LoginInterceptor implements HandlerInterceptor {

//    @Resource
//    private StringRedisTemplate stringRedisTemplate;
//
//    public LoginInterceptor(StringRedisTemplate stringRedisTemplate) {
//        this.stringRedisTemplate = stringRedisTemplate;
//    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
//
//        // 1.获取session(浏览器请求并携带cookie,自动携带session)
//        HttpSession session = request.getSession();
//
//        // 2.获取session的用户
//        Object user = session.getAttribute("user");
//
//        // 3.判断用户是否存在
//        if (user == null) {
//            // 4.不存在，拦截，返回401状态码
//            response.setStatus(401);
//            return false;
//        }
//
//        // 5.存在，保存用户信息到ThreadLocal
//        UserHolder.saveUser((UserDTO) user);
//
//        // 放行
//        return true;
        // 1.获取请求体的token
//        String token = request.getHeader("authorization");
//        if(StrUtil.isBlank(token)){
//            // 不存在， 拦截， 返回401状态码
//            response.setStatus(401);
//            return false;
//        }
//
//        // 基于token获取redis中的用户
//        String key = RedisConstants.LOGIN_USER_KEY + token;
//        Map<Object, Object> usermap = stringRedisTemplate.opsForHash().entries(RedisConstants.LOGIN_USER_KEY + token);
//
//        // 判断用户是否存在
//        if(usermap.isEmpty()){
//            response.setStatus(401);
//            return false;
//        }
//
//        // 将查询到的hash数据转为为UserDto对象
//        UserDTO userDTO = BeanUtil.fillBeanWithMap(usermap, new UserDTO(), false);
//
//        // 保存用户信息到ThreadLocal
//        UserHolder.saveUser(userDTO);
//
//        // 刷新token有效期
//        stringRedisTemplate.expire(key, RedisConstants.LOGIN_USER_TTL, TimeUnit.SECONDS);

        // 1，判断是否需要拦截(ThreadLocal)
        if(UserHolder.getUser() == null){
            // 没有，需要拦截，设置状态码
            response.setStatus(401);
            // 拦截
            return false;
        }
        // 有用户，则放行
        return true;


    }

    @Override
    public void postHandle(HttpServletRequest request, HttpServletResponse response, Object handler, ModelAndView modelAndView) throws Exception {
        HandlerInterceptor.super.postHandle(request, response, handler, modelAndView);
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) throws Exception {
        // 移除用户
        UserHolder.removeUser();
    }
}
