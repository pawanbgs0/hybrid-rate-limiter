-- KEYS[1] = Redis key
-- ARGV[1] = current timestamp (ms)
-- ARGV[2] = refill rate (tokens/ms)
-- ARGV[3] = capacity
-- ARGV[4] = expiration (ms)

local key = KEYS[1]
local now = tonumber(ARGV[1])
local refill_rate = tonumber(ARGV[2])
local capacity = tonumber(ARGV[3])
local expiration = tonumber(ARGV[4])

-- Fail open on bad config
if capacity <= 0 or refill_rate <= 0 then
    return {1, capacity, now + math.ceil((1) / refill_rate)}
end

-- Read state
local data = redis.call("HMGET", key, "tokens", "ts")
local tokens = tonumber(data[1]) or capacity
local ts = tonumber(data[2]) or now

-- Refill
local elapsed = math.max(0, now - ts)
local refill = elapsed * refill_rate
tokens = math.min(capacity, tokens + refill)

-- Consume
local allowed = 0
if tokens >= 1 then
    tokens = tokens - 1
    allowed = 1
end

-- Calculate next reset timestamp (when 1 token is available)
local reset_ms = now
if tokens < 1 then
    reset_ms = now + math.ceil((1 - tokens) / refill_rate)
end

-- Persist
redis.call("HSET", key, "tokens", tokens, "ts", now)
redis.call("PEXPIRE", key, expiration)

return {allowed, tokens, reset_ms}
