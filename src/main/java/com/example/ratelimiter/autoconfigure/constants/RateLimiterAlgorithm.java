package com.example.ratelimiter.autoconfigure.constants;

    public enum RateLimiterAlgorithm {
        IN_MEMORY_FIXED_WINDOW,
        IN_MEMORY_TOKEN_BUCKET,
        REDIS_TOKEN_BUCKET,
        NO_OP;

        public static final String IN_MEMORY_FIXED_WINDOW_STRING = "IN_MEMORY_FIXED_WINDOW";
        public static final String IN_MEMORY_TOKEN_BUCKET_STRING = "IN_MEMORY_TOKEN_BUCKET";
        public static final String REDIS_TOKEN_BUCKET_STRING = "REDIS_TOKEN_BUCKET";
        public static final String NO_OP_STRING = "NO_OP";
    }
