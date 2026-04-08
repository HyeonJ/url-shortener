package com.shortly.url.mapper;

import com.shortly.url.entity.Url;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

@Mapper
public interface UrlMapper {

    void insert(Url url);

    Url findByShortCode(@Param("shortCode") String shortCode);

    Url findByOriginalUrlAndExpiresAt(@Param("originalUrl") String originalUrl,
                                      @Param("expiresAt") LocalDateTime expiresAt);

    List<Url> findAllActive(@Param("offset") int offset,
                            @Param("size") int size,
                            @Param("sortColumn") String sortColumn,
                            @Param("sortDirection") String sortDirection);

    long countAllActive();

    int deactivate(@Param("shortCode") String shortCode);

    int incrementClickCount(@Param("id") Long id);
}
