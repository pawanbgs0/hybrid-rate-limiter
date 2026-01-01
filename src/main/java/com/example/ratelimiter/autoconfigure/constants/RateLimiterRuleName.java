package com.example.ratelimiter.autoconfigure.constants;

public enum RateLimiterRuleName {
        IP_LIMIT,
        USER_ID_LIMIT,
        NO_OP;

        public static final String IP_LIMIT_STRING = "IP_LIMIT";
        public static final String USER_ID_LIMIT_STRING = "USER_ID_LIMIT";
        public static final String NO_OP_STRING = "NO_OP";
    }