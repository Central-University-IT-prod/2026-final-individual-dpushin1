package com.lotty.service;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import lombok.extern.slf4j.Slf4j;
import org.springframework.expression.Expression;
import org.springframework.expression.ExpressionParser;
import org.springframework.expression.spel.standard.SpelExpressionParser;
import org.springframework.expression.spel.support.MapAccessor;
import org.springframework.expression.spel.support.SimpleEvaluationContext;
import org.springframework.stereotype.Service;

@Service
@Slf4j
public class TargetingService {
    // Решил не использовать свой с прошлого этапа, по времени не успеваю, не хочу чуть что словить
    // ошибки)
    private final ExpressionParser parser = new SpelExpressionParser();

    private final Cache<String, Expression> expressionCache =
            Caffeine.newBuilder().maximumSize(1000).expireAfterAccess(24, TimeUnit.HOURS).build();

    public boolean match(String rule, Map<String, Object> context) {
        if (rule == null || rule.isBlank()) {
            return true;
        }

        try {
            Expression expression = expressionCache.get(rule, parser::parseExpression);

            SimpleEvaluationContext evalContext =
                    SimpleEvaluationContext.forPropertyAccessors(new MapAccessor())
                            .withRootObject(context)
                            .build();

            Boolean result = expression.getValue(evalContext, Boolean.class);

            // По ТЗ, если у пользователя нет нужного атрибута, сравнение считается false
            return result != null && result;

        } catch (Exception e) {
            log.warn(
                    "Ошибка вычисления таргетинга для правила: '{}'. Ошибка: {}",
                    rule,
                    e.getMessage());
            return false;
        }
    }
}
