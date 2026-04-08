package com.shortly.url.dto;

import com.shortly.click.dto.DailyClick;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;

import java.util.List;

@Getter
@Builder
@AllArgsConstructor
public class UrlStatsResponse {

    private String shortCode;
    private long totalClicks;
    private List<DailyClick> dailyClicks;
}
