-- KEYS[1] = Redis key (ratelimit:<something>)
-- ARGV[1] = current timestamp in milliseconds
-- ARGV[2] = refill rate (tokens per millisecond)
-- ARGV[3] = bucket capacity

local key = KEYS[1]
local now = tonumber(ARGV[1])
local refill_rate = tonumber(ARGV[2])
local capacity = tonumber(ARGV[3])

-- Read existing bucket data
local data = redis.call("HMGET", key, "tokens", "ts")
local tokens = tonumber(data[1])
local ts = tonumber(data[2])

-- If bucket does not exist, initialize it
if tokens == nil or ts == nil then
    tokens = capacity
    ts = now
end

-- Calculate elapsed time
local elapsed = math.max(0, now - ts)

-- Refill tokens
local refill = elapsed * refill_rate
tokens = math.min(capacity, tokens + refill)

-- Decide allow / deny
local allowed = 0
if tokens >= 1 then
    tokens = tokens - 1
    allowed = 1
end

-- Save updated bucket
redis.call("HMSET", key, "tokens", tokens, "ts", now)

-- Set expiry to auto-clean unused buckets (1 hour)
redis.call("PEXPIRE", key, 3600000)

return allowed
