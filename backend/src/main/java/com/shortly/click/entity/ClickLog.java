package com.shortly.click.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ClickLog {

    private Long id;
    private Long urlId;
    private LocalDateTime clickedAt;
    private String ipAddress;
    private String referer;
    private String userAgent;
}
