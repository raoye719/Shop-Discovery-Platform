local key = KEYS[1]; -- 锁的key
local threadId = ARGV[1];
local releaseTime = ARGV[2];

-- 判断当前锁是否还是被自己锁持有
if (redis.call('HINCRBY', key, threadId) == 0) then
    return nil; -- 如果不是自己的，直接返回
end

-- 是自己的锁，则重入次数-1
local count = redis.call('HINCRBY', key, threadId, -1);

-- 判断是否冲入次数已经为零
if (count > 0) then
    -- 大于0说明不能释放锁
    redis.call('expire', key, releaseTime);
    return nil;
else
    redis.call('del', key);
    return nil;
end