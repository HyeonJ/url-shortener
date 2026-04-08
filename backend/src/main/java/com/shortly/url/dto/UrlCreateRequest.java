package com.shortly.url.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
@AllArgsConstructor
public class UrlCreateRequest {

    private String originalUrl;
    private Integer expiresInDays;
}
