package az.iktex.organization.structure.testders.logging;

import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Pointcut;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.stereotype.Component;

import java.util.Arrays;

@Slf4j
@Aspect
@Component
public class LoggingAspect {

    @Pointcut("within(az.iktex.organization.structure.testders.controller..*)")
    public void controllerLayer() {
    }

    @Pointcut("within(az.iktex.organization.structure.testders.service..*)")
    public void serviceLayer() {
    }

    @Around("controllerLayer() || serviceLayer()")
    public Object logAround(ProceedingJoinPoint pjp) throws Throwable {
        MethodSignature signature = (MethodSignature) pjp.getSignature();
        String className = signature.getDeclaringType().getSimpleName();
        String methodName = className + "." + signature.getName();
        boolean isController = pjp.getSignature().getDeclaringTypeName().contains(".controller.");
        String args = Arrays.toString(maskSensitiveArgs(signature.getParameterNames(), pjp.getArgs()));

        if (isController) {
            log.info("--> {} args={}", methodName, args);
        } else {
            log.debug("--> {} args={}", methodName, args);
        }

        long start = System.currentTimeMillis();
        try {
            Object result = pjp.proceed();
            long duration = System.currentTimeMillis() - start;

            if (isController) {
                log.info("<-- {} ({} ms)", methodName, duration);
            } else {
                log.debug("<-- {} ({} ms)", methodName, duration);
            }
            return result;
        } catch (Throwable ex) {
            long duration = System.currentTimeMillis() - start;
            // Stack trace burada yazılmır, onu GlobalExceptionHandler yazacaq
            if (isController) {
                log.info("<x- {} ({} ms) {}: {}", methodName, duration, ex.getClass().getSimpleName(), ex.getMessage());
            } else {
                log.debug("<x- {} ({} ms) {}: {}", methodName, duration, ex.getClass().getSimpleName(), ex.getMessage());
            }
            // Xətanı yenidən atırıq ki, GlobalExceptionHandler onu tutsun
            throw ex;
        }
    }

    // Həssas parametrlərin (şifrə, token, authorization başlığı və s.) loqa düşməsinin qarşısını alır
    private Object[] maskSensitiveArgs(String[] paramNames, Object[] args) {
        if (args == null || args.length == 0) {
            return args;
        }
        Object[] masked = Arrays.copyOf(args, args.length);
        for (int i = 0; i < masked.length; i++) {
            String name = (paramNames != null && i < paramNames.length && paramNames[i] != null)
                    ? paramNames[i].toLowerCase()
                    : "";

            // Parametr adına görə maskalama
            if (name.contains("password") || name.contains("secret")
                    || name.contains("token") || name.contains("authorization")) {
                masked[i] = "***";
                continue;
            }

            // Parametr adı əlçatan olmasa belə Bearer token və JWT dəyərlərini maskalayırıq
            if (masked[i] instanceof String s) {
                if (s.startsWith("Bearer ") || s.matches("^[A-Za-z0-9_-]+\\.[A-Za-z0-9_-]+\\.[A-Za-z0-9_-]+$")) {
                    masked[i] = "***";
                }
            }
        }
        return masked;
    }
}