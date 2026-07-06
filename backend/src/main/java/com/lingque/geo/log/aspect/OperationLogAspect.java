package com.lingque.geo.log.aspect;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.lingque.geo.auth.UserContext;
import com.lingque.geo.log.annotation.OperationLog;
import com.lingque.geo.log.service.OperationLogService;
import jakarta.servlet.http.HttpServletRequest;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

@Aspect
@Component
public class OperationLogAspect {

    private static final Logger logger = LoggerFactory.getLogger(OperationLogAspect.class);

    private final OperationLogService operationLogService;
    private final ObjectMapper objectMapper;

    public OperationLogAspect(OperationLogService operationLogService, ObjectMapper objectMapper) {
        this.operationLogService = operationLogService;
        this.objectMapper = objectMapper;
    }

    @Around("@annotation(operationLog)")
    public Object around(ProceedingJoinPoint joinPoint, OperationLog operationLog) throws Throwable {
        long startTime = System.currentTimeMillis();

        HttpServletRequest request = getRequest();

        String module = operationLog.module();
        String operation = operationLog.operation();
        String description = operationLog.description();

        if (module.isBlank()) {
            module = getModuleFromClassName(joinPoint.getTarget().getClass().getSimpleName());
        }
        if (operation.isBlank()) {
            MethodSignature signature = (MethodSignature) joinPoint.getSignature();
            operation = signature.getMethod().getName();
        }
        if (description.isBlank()) {
            description = module + " - " + operation;
        }

        String requestMethod = request != null ? request.getMethod() : "";
        String requestUrl = request != null ? request.getRequestURI() : "";
        String ipAddress = request != null ? getClientIp(request) : "";
        String userAgent = request != null ? request.getHeader("User-Agent") : "";

        String requestParams = "";
        try {
            Object[] args = joinPoint.getArgs();
            if (args != null && args.length > 0) {
                requestParams = objectMapper.writeValueAsString(filterSensitiveArgs(args));
                if (requestParams.length() > 2000) {
                    requestParams = requestParams.substring(0, 2000) + "...";
                }
            }
        } catch (Exception e) {
            logger.debug("序列化请求参数失败", e);
        }

        Long tenantId = UserContext.getTenantId();
        Long userId = UserContext.getUserId();
        String username = UserContext.getUsername();

        int responseStatus = 200;
        Object result = null;

        try {
            result = joinPoint.proceed();
            return result;
        } catch (Throwable e) {
            responseStatus = 500;
            throw e;
        } finally {
            try {
                long executionTime = System.currentTimeMillis() - startTime;

                operationLogService.log(
                        tenantId,
                        userId,
                        username != null ? username : "",
                        module,
                        operation,
                        description,
                        requestMethod,
                        requestUrl,
                        requestParams,
                        responseStatus,
                        ipAddress,
                        userAgent,
                        executionTime
                );
            } catch (Exception e) {
                logger.error("记录操作日志失败", e);
            }
        }
    }

    private HttpServletRequest getRequest() {
        try {
            ServletRequestAttributes attributes =
                    (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
            return attributes != null ? attributes.getRequest() : null;
        } catch (Exception e) {
            return null;
        }
    }

    private String getClientIp(HttpServletRequest request) {
        String ip = request.getHeader("X-Forwarded-For");
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("X-Real-IP");
        }
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("Proxy-Client-IP");
        }
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("WL-Proxy-Client-IP");
        }
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getRemoteAddr();
        }
        if (ip != null && ip.contains(",")) {
            ip = ip.split(",")[0].trim();
        }
        return ip;
    }

    private String getModuleFromClassName(String className) {
        if (className.endsWith("Controller")) {
            return className.replace("Controller", "");
        }
        if (className.endsWith("Service")) {
            return className.replace("Service", "");
        }
        return className;
    }

    private Object[] filterSensitiveArgs(Object[] args) {
        return java.util.Arrays.stream(args)
                .filter(arg -> arg != null
                        && !(arg instanceof jakarta.servlet.http.HttpServletRequest)
                        && !(arg instanceof jakarta.servlet.http.HttpServletResponse)
                        && !(arg instanceof org.springframework.web.multipart.MultipartFile))
                .toArray();
    }
}
