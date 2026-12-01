package com.itheima;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

@SpringBootTest //先初始ioc容器 再执行测试
public class ReidsTest {
    @Autowired
    private StringRedisTemplate stringRedisTemplate;

    @Test
    public void testSet(){
        ValueOperations<String, String> operation = stringRedisTemplate.opsForValue();

        operation.set("username","zhangsan");

    }

    @Test
    public void testGe(){
        ValueOperations<String, String> operation = stringRedisTemplate.opsForValue();

        System.out.println(operation.get("username"));
    }
}
