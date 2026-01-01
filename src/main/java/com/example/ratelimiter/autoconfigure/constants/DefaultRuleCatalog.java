package com.example.ratelimiter.autoconfigure.constants;

public enum DefaultRuleCatalog {

    IP_LIMIT("IP_LIMIT", RuleType.IP),
    USER_ID_LIMIT("USER_ID_LIMIT", RuleType.USER),
    API_LIMIT("API_LIMIT", RuleType.API),
    PRINCIPAL_LIMIT("PRINCIPAL_LIMIT", RuleType.PRINCIPAL);

    private final String name;
    private final RuleType defaultType;

    DefaultRuleCatalog(String name, RuleType defaultType) {
        this.name = name;
        this.defaultType = defaultType;
    }

    public static RuleType defaultTypeFor(String name) {
        for (DefaultRuleCatalog rule : values()) {
            if (rule.name.equals(name)) {
                return rule.defaultType;
            }
        }
        throw new IllegalArgumentException("Unknown rule name: " + name);
    }
}
