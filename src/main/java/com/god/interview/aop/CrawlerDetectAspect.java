package com.god.interview.aop;

import cn.dev33.satoken.stp.StpUtil;
import com.god.interview.annotation.CrawlerDetect;
import com.god.interview.common.ErrorCode;
import com.god.interview.exception.BusinessException;
import com.god.interview.manager.CounterManager;
import com.god.interview.model.entity.User;
import com.god.interview.service.UserService;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Before;
import org.aspectj.lang.reflect.MethodSignature;
import org.redisson.api.RedissonClient;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.util.concurrent.TimeUnit;

@Aspect
@Component
@Slf4j
public class CrawlerDetectAspect {
    @Resource
    private UserService userService;
    @Resource
    private CounterManager counterManager;

    @Before("@annotation(crawlerDetect)")
    public void crawlerDetect(CrawlerDetect crawlerDetect) {
        Long loginUserId = StpUtil.getLoginIdAsLong();
        String key = crawlerDetect.key() + ":" + loginUserId;

        long count = counterManager.incrAndGetCounter(key, 1, TimeUnit.MINUTES, 180);
        if (count > crawlerDetect.banCount()) {
            // 封号
            User updateUser = new User();
            updateUser.setId(loginUserId);
            updateUser.setUserRole("ban");
            userService.updateById(updateUser);
            // 踢下线
            StpUtil.kickout(loginUserId);
            throw new BusinessException(ErrorCode.NO_AUTH_ERROR, "访问次数过多， 已被封号");
        } else if (count == crawlerDetect.warnCount()) {
            throw new BusinessException(ErrorCode.OPERATION_TOO_FREQUENT, "警告：访问太频繁");
        }
    }
}
