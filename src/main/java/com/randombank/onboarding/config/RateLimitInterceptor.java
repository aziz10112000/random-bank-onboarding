package com.randombank.onboarding.config;

import com.randombank.onboarding.exception.RateLimitExceededException;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.util.Deque;
import java.util.concurrent.ConcurrentLinkedDeque;

@Component
public class RateLimitInterceptor implements HandlerInterceptor {

    private final int maxRequestsPerSecond;
    private final Deque<Long> requestTimestamps = new ConcurrentLinkedDeque<>();

    public RateLimitInterceptor(BankProperties bankProperties) {
        this.maxRequestsPerSecond = bankProperties.getRateLimit().getMaxRequestsPerSecond();
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        long now = System.currentTimeMillis();
        long windowStart = now - 1000L;

        synchronized (requestTimestamps) {
            while (!requestTimestamps.isEmpty() && requestTimestamps.peekFirst() < windowStart) {
                requestTimestamps.pollFirst();
            }
            if (requestTimestamps.size() >= maxRequestsPerSecond) {
                throw new RateLimitExceededException(
                        "System busy: legacy database limit of " + maxRequestsPerSecond + " requests/sec reached. Please retry shortly.");
            }
            requestTimestamps.addLast(now);
        }
        return true;
    }
}