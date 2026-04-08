package com.shortly.url.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface UrlBlacklistMapper {

    boolean existsByDomain(@Param("domain") String domain);
}
