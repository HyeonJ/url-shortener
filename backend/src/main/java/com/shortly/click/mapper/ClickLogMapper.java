package com.shortly.click.mapper;

import com.shortly.click.dto.DailyClick;
import com.shortly.click.entity.ClickLog;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface ClickLogMapper {

    void insert(ClickLog clickLog);

    List<DailyClick> findDailyClicksByUrlId(@Param("urlId") Long urlId,
                                            @Param("days") int days);
}
