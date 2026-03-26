package com.lotty.repository;

import com.lotty.entity.Event;
import java.util.List;

public interface EventRepositoryCustom {
    // вместо saveAll, чтобы одна проблема не ломала всю пачку
    int saveBatchNative(List<Event> events);
}
