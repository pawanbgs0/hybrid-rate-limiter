package com.example.ratelimiter.web.dto.rules;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class CreateRateLimitRuleRequestDTO extends BaseRuleConfigDTO {

    @NotBlank
    private String name;
}

