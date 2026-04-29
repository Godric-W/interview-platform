package com.god.interview.satoken;

import cn.dev33.satoken.interceptor.SaInterceptor;
import cn.dev33.satoken.router.SaRouter;
import cn.dev33.satoken.stp.StpUtil;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * satoken全局拦截器（为了支持权限注解）
 */
@Configuration
public class SaTokenConfigure implements WebMvcConfigurer {
    // 注册 Sa-Token 拦截器，打开注解式鉴权功能
    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        // 注册 Sa-Token 拦截器
        registry.addInterceptor(new SaInterceptor(handler -> {
            // --- 物理校验规则 ---
            SaRouter.match("/**")
                    .notMatch(
                            "/user/login",
                            "/user/register",
                            "/doc.html",           // Swagger 首页
                            "/swagger-resources/**",
                            "/webjars/**",
                            "/v2/api-docs",        // Swagger 接口数据
                            "/v3/api-docs",        // OpenAPI 3 接口数据
                            "/favicon.ico"
                    )
                    .check(r -> StpUtil.checkLogin());
        })).addPathPatterns("/**");
    }

}
