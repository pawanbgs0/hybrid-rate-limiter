package com.example.ratelimiter.web.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class RateLimitContextDTO {

    @NotBlank
    private String principal;

    @NotBlank
    private String ip;

    private String userId;

    @NotBlank
    private String path;

    @NotBlank
    private String method;
}
