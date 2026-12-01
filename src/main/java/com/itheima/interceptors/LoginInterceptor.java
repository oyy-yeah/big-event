package com.itheima.interceptors;

import com.itheima.utils.JwtUtil;
import com.itheima.utils.ThreadLocalUtil;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.lang.Nullable;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.Map;

@Component
public class LoginInterceptor implements HandlerInterceptor {
    @Autowired
    private StringRedisTemplate stringRedisTemplate;
    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        // 1. 获取请求头中的 Authorization
        String token = request.getHeader("Authorization");

        // 2. 判断是否为空（没带令牌直接打回）
        if (token == null || token.trim().isEmpty()) {
            response.setStatus(401);
            return false;
        }

        // 3. 截取掉前面的 "Bearer " 前缀（如果有的话）
        if (token.startsWith("Bearer ")) {
            token = token.substring(7); // 截掉前7个字符
        }

        // 4. 开始验证令牌
        try {
            ValueOperations<String, String> operations = stringRedisTemplate.opsForValue();
            String redisToKen = operations.get(token);

            if (redisToKen == null ) {
                throw new RuntimeException();
            }

            Map<String, Object> claims = JwtUtil.parseToken(token);
            //业务数据放到threadlocal中
            ThreadLocalUtil.set(claims);

            // 解析成功，说明令牌合法且未过期
            return true; // 放行
        } catch (Exception e) {
            // 解析失败（伪造、过期、格式错误）
            e.printStackTrace();
            response.setStatus(401);
            return false;
        }
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, @Nullable Exception ex) throws Exception {
        ThreadLocalUtil.remove();
    }
}