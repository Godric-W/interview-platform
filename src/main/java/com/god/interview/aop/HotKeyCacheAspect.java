package com.god.interview.aop;

import com.god.interview.annotation.HotKeyCache;
import com.jd.platform.hotkey.client.callback.JdHotKeyStore;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.redisson.api.RBucket;
import org.redisson.api.RedissonClient;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.util.Random;
import java.util.concurrent.TimeUnit;

@Aspect
@Component
@Slf4j
public class HotKeyCacheAspect {

    @Resource
    private RedissonClient redissonClient;

    @Around("@annotation(hotKeyCache)")
    public Object doCache(ProceedingJoinPoint joinPoint, HotKeyCache hotKeyCache) throws Throwable {
        // 1. 物理抓取 ID（不用表达式，直接硬找参数名）
        Object idValue = getIdValue(joinPoint);

        if (idValue == null || "null".equals(String.valueOf(idValue))) {
            log.error("HotKey AOP 无法获取有效 ID，跳过缓存逻辑！");
            return joinPoint.proceed();
        }

        String key = hotKeyCache.prefix() + ":" + idValue;

        // 2. L1: Hotkey
        if (JdHotKeyStore.isHotKey(key)) {
            Object cachedVO = JdHotKeyStore.get(key);
            if (cachedVO != null) return cachedVO;
        }

        // 3. L2: Redisson
        RBucket<Object> bucket = redissonClient.getBucket(key);
        Object redisVO = bucket.get();
        if (redisVO != null) {
            JdHotKeyStore.smartSet(key, redisVO);
            return redisVO;
        }

        // 4. L3: DB 逻辑
        Object result = joinPoint.proceed();

        // 5. 后置写回
        if (result != null) {
            bucket.set(result, hotKeyCache.expire()+ new Random().nextInt(600), TimeUnit.SECONDS);
            JdHotKeyStore.smartSet(key, result);
        }
        return result;
    }

    /**
     * 改进后的 ID 抓取逻辑：更稳健
     */
    private Object getIdValue(ProceedingJoinPoint joinPoint) {
        // 1. 先尝试按名字找（解决 id 是基础类型 Long 的情况）
        Object idByNames = getArgumentByName(joinPoint, "id");
        if (idByNames != null) return idByNames;

        // 2. 遍历所有参数寻找包含 getId() 的对象（解决 id 在 Request 对象里的情况）
        Object[] args = joinPoint.getArgs();
        for (Object arg : args) {
            if (arg == null || arg instanceof HttpServletRequest || arg instanceof HttpServletResponse) {
                continue; // 物理跳过请求响应等内置对象
            }
            try {
                // 尝试反射获取 getId
                return arg.getClass().getMethod("getId").invoke(arg);
            } catch (Exception ignored) {
                // 这个对象没有 getId 方法，物理跳过，找下一个
            }
        }
        return null; // 实在找不到的物理保底
    }

    /**
     * 直接找名为 "id" 的参数值
     */
    private Object getArgumentByName(ProceedingJoinPoint joinPoint, String targetName) {
        MethodSignature sig = (MethodSignature) joinPoint.getSignature();
        String[] names = sig.getParameterNames();
        Object[] args = joinPoint.getArgs();
        for (int i = 0; i < names.length; i++) {
            if (targetName.equals(names[i])) return args[i];
        }
        return null;
    }
}