package com.kiosk.chipotle.demo.global.config;

import com.kiosk.chipotle.demo.global.auth.StaffAuthInterceptor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class WebConfig implements WebMvcConfigurer {

    private final StaffAuthInterceptor staffAuthInterceptor;

    public WebConfig(StaffAuthInterceptor staffAuthInterceptor) {
        this.staffAuthInterceptor = staffAuthInterceptor;
    }

    /** 직원 키 검사는 /api/staff/** 에만 적용한다. 고객용 API는 인증이 없다 (API명세 1.3). */
    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(staffAuthInterceptor)
                .addPathPatterns("/api/staff/**");
    }
}
