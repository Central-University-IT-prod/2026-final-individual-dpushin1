package com.lotty.service;

public interface BucketingService {
    int MAX_BUCKETS = 10000;

    // TODO Пересмотреть - может перейти только на salt или только на experimentKey!!!
    int getBucket(String entityId, String experimentKey, String salt);
}
