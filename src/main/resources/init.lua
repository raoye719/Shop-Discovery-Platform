-- KEYS[1]: stream名称 (stream.orders)
-- ARGV[1]: 消费者组名称 (g1)

-- 检查stream是否存在
local exists = redis.call('exists', KEYS[1])

if exists == 0 then
    -- 如果stream不存在，使用MKSTREAM选项创建
    redis.call('XGROUP', 'CREATE', KEYS[1], ARGV[1], '0', 'MKSTREAM')
    return 1 -- 表示新创建
end

return 0