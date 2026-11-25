package com.itheima;

import com.itheima.controller.UserController;
import com.itheima.config.WebConfig;
import com.itheima.interceptors.LoginInterceptor;
import com.itheima.mapper.UserMapper;
import com.itheima.service.UserService;
import com.itheima.service.impl.UserServiceImpl;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.aop.support.AopUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.EnableAspectJAutoProxy;
import org.springframework.context.annotation.Import;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 测试类：验证 Spring 容器中的 <b>Bean 注入</b> 与 <b>AOP 切面日志输出</b> 是否正常。
 *
 * <p>运行方式（命令行）：{@code mvn test -Dtest=BeanInjectAopTest}
 * <br>IDEA：右键本类 → Run 'BeanInjectAopTest'</p>
 *
 * <p>说明：项目主代码目前还没有切面，所以本测试类在内部用 {@link TestConfiguration}
 * 定义了一个演示用的 Service Bean + 一个 {@link Aspect} 日志切面，
 * 用它来验证“AOP 代理是否生效、切面日志是否输出到控制台”。
 * 主代码（com.itheima 下的业务类）一行都没有改动。</p>
 */
@SpringBootTest
@Import(BeanInjectAopTest.AopDemoConfig.class)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class BeanInjectAopTest {

    private static final Logger log = LoggerFactory.getLogger(BeanInjectAopTest.class);

    @Autowired
    private ApplicationContext applicationContext;

    @Autowired
    private UserController userController;

    @Autowired
    private UserService userService;

    @Autowired
    private UserMapper userMapper;

    @Autowired
    private LoginInterceptor loginInterceptor;

    @Autowired
    private WebConfig webConfig;

    @Autowired
    private DemoOrderService demoOrderService;

    // ==================================================================
    // 测试一：Bean 注入
    // ==================================================================
    @Test
    @Order(1)
    @DisplayName("1. 验证 Spring 容器启动与 Bean 注入")
    void verifyBeanInjection() {
        line();
        System.out.println("  [1] 验证 Bean 注入");
        line();

        // 1. 容器启动
        assertThat(applicationContext).isNotNull();
        String[] beanNames = applicationContext.getBeanDefinitionNames();
        System.out.println("  容器类型        : " + applicationContext.getClass().getSimpleName());
        System.out.println("  Bean 定义数量    : " + applicationContext.getBeanDefinitionCount());
        System.out.println("  Bean 名称数量    : " + beanNames.length);
        log.info("[Bean 注入] 容器启动成功，共注册 {} 个 Bean", applicationContext.getBeanDefinitionCount());

        // 2. 各层 Bean 是否存在
        assertThat(userController).isNotNull();
        assertThat(userService).isNotNull();
        assertThat(userMapper).isNotNull();
        assertThat(loginInterceptor).isNotNull();
        assertThat(webConfig).isNotNull();
        System.out.println("  √ Controller  : " + simpleName(userController.getClass()));
        System.out.println("  √ Service     : " + simpleName(userService.getClass()));
        System.out.println("  √ Mapper      : " + simpleName(userMapper.getClass()) + "（MyBatis 动态代理）");
        System.out.println("  √ Interceptor : " + simpleName(loginInterceptor.getClass()) + "（@Component）");
        System.out.println("  √ Config      : " + simpleName(webConfig.getClass()) + "（@Configuration）");

        // 3. 实现类是否正确（@Service 扫描到 UserServiceImpl）
        assertThat(userService).isInstanceOf(UserServiceImpl.class);
        System.out.println("  √ 接口与实现匹配 : UserService -> " + simpleName(userService.getClass()));

        // 4. 字段注入（@Autowired）验证：注入的对象必须是容器里的同一个单例
        Object injectedService = ReflectionTestUtils.getField(userController, "userService");
        assertThat(injectedService).isSameAs(userService);
        System.out.println("  √ UserController.userService 已由 @Autowired 注入，且与容器中实例相同");

        Object injectedMapper = ReflectionTestUtils.getField(applicationContext.getBean(UserServiceImpl.class), "userMapper");
        assertThat(injectedMapper).isSameAs(userMapper);
        System.out.println("  √ UserServiceImpl.userMapper 已由 @Autowired 注入，且与容器中实例相同");

        Object injectedInterceptor = ReflectionTestUtils.getField(webConfig, "loginInterceptor");
        assertThat(injectedInterceptor).isSameAs(loginInterceptor);
        System.out.println("  √ WebConfig.loginInterceptor 已由 @Autowired 注入，且与容器中实例相同");

        // 5. Mapper 是通过 @Mapper 扫描生成的代理对象
        assertThat(userMapper.getClass().getName()).contains("$Proxy");
        System.out.println("  √ Mapper 是 MyBatis 生成的代理对象: " + userMapper.getClass().getName());

        System.out.println();
        log.info("[Bean 注入] 全部验证通过 √");
    }

    // ==================================================================
    // 测试二：AOP 日志输出
    // ==================================================================
    @Test
    @Order(2)
    @DisplayName("2. 验证 AOP 代理与切面日志输出")
    void verifyAopLog() {
        line();
        System.out.println("  [2] 验证 AOP 切面日志输出");
        line();

        // 1. 注入进来的是代理对象，而不是原始对象
        assertThat(AopUtils.isAopProxy(demoOrderService)).isTrue();
        assertThat(demoOrderService.getClass().getName()).contains("$$SpringCGLIB$$");
        System.out.println("  原始类型        : " + DemoOrderServiceImpl.class.getName());
        System.out.println("  实际代理类型    : " + demoOrderService.getClass().getName());
        System.out.println("  是否 AOP 代理   : " + AopUtils.isAopProxy(demoOrderService)
                + "（CGLIB: " + AopUtils.isCglibProxy(demoOrderService) + "）");
        log.info("[AOP] 业务 Bean 已被切面代理: {}", demoOrderService.getClass().getName());

        // 2. 调用业务方法，切面会打印日志
        System.out.println("  ---- 调用业务方法 createOrder(\"iPhone 15\", 2) ----");
        String orderNo = demoOrderService.createOrder("iPhone 15", 2);
        System.out.println("  ---- 业务方法调用结束，返回值: " + orderNo + " ----");

        // 3. 切面确实执行了
        List<String> records = AopLogAspect.RECORDS;
        assertThat(records).isNotEmpty();
        assertThat(String.join("\n", records))
                .contains("[AOP-前置]")
                .contains("[AOP-后置]");
        assertThat(orderNo).startsWith("ORDER-");

        System.out.println();
        System.out.println("  切面捕获到的日志（" + records.size() + " 条）：");
        for (String r : records) {
            System.out.println("    " + r);
        }

        System.out.println();
        System.out.println("  控制台同时输出了切面日志（logger: " + AopLogAspect.class.getName() + "）");
        System.out.println();
        log.info("[AOP] 切面日志输出正常，共 {} 条 √", records.size());

        System.out.println();
        line();
        System.out.println("  验证结果：Bean 注入 √    AOP 代理 √    AOP 日志输出 √");
        line();
    }

    // ==================================================================
    // 测试专用配置：演示 Service + 日志切面
    // ==================================================================
    @TestConfiguration
    @EnableAspectJAutoProxy(proxyTargetClass = true)
    static class AopDemoConfig {

        @Bean
        public DemoOrderService demoOrderService() {
            return new DemoOrderServiceImpl();
        }

        @Bean
        public AopLogAspect aopLogAspect() {
            return new AopLogAspect();
        }
    }

    /** 演示用的业务接口 */
    public interface DemoOrderService {
        String createOrder(String goods, int count);
    }

    /** 演示用的业务实现 */
    public static class DemoOrderServiceImpl implements DemoOrderService {
        private static final AtomicInteger SEQ = new AtomicInteger(1000);

        @Override
        public String createOrder(String goods, int count) {
            System.out.println("    [业务方法] 正在创建订单：商品=" + goods + ", 数量=" + count);
            return "ORDER-" + SEQ.getAndIncrement();
        }
    }

    /** 日志切面：在演示方法执行前后打印日志 */
    @Aspect
    public static class AopLogAspect {

        private static final Logger AOP_LOG = LoggerFactory.getLogger(AopLogAspect.class);

        /** 切面执行记录，供测试断言使用 */
        static final List<String> RECORDS = new CopyOnWriteArrayList<>();

        @Around("execution(* com.itheima..*.createOrder(..))")
        public Object aroundCreateOrder(ProceedingJoinPoint pjp) throws Throwable {
            String method = pjp.getSignature().toShortString();
            String args = java.util.Arrays.toString(pjp.getArgs());

            String pre = "[AOP-前置] 目标方法: " + method + " | 参数: " + args;
            System.out.println("    " + pre);
            AOP_LOG.info(pre);
            RECORDS.add(pre);

            long start = System.currentTimeMillis();
            try {
                Object result = pjp.proceed();

                long cost = System.currentTimeMillis() - start;
                String post = "[AOP-后置] 返回值: " + result + " | 耗时: " + cost + "ms";
                System.out.println("    " + post);
                AOP_LOG.info(post);
                RECORDS.add(post);
                return result;
            } catch (Throwable e) {
                String err = "[AOP-异常] " + e.getMessage();
                System.out.println("    " + err);
                AOP_LOG.error(err, e);
                RECORDS.add(err);
                throw e;
            }
        }
    }

    // ==================================================================
    // 工具方法
    // ==================================================================

    private static String simpleName(Class<?> type) {
        String name = type.getName();
        return name.substring(name.lastIndexOf('.') + 1);
    }

    private static void line() {
        System.out.println("================================================================");
    }
}
