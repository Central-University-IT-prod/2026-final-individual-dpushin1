package com.lotty.service;

import java.nio.charset.StandardCharsets;
import net.jpountz.xxhash.XXHash64;
import net.jpountz.xxhash.XXHashFactory;
import org.springframework.stereotype.Service;

@Service
public class XxHashBucketingService implements BucketingService {
    private static final long GLOBAL_SEED = 1828459045L;
    private static final XXHash64 hasher = XXHashFactory.fastestInstance().hash64();

    @Override
    public int getBucket(String entityId, String experimentKey, String salt) {
        String key = entityId + ":" + experimentKey + ":" + salt;
        byte[] data = key.getBytes(StandardCharsets.UTF_8);
        long hash = hasher.hash(data, 0, data.length, GLOBAL_SEED);

        return (int) Long.remainderUnsigned(hash, MAX_BUCKETS);
    }
}
