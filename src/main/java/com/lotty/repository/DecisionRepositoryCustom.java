package com.lotty.repository;

import com.lotty.entity.Decision;
import java.util.List;

public interface DecisionRepositoryCustom {
    int saveBatchNative(List<Decision> decisions);
}
