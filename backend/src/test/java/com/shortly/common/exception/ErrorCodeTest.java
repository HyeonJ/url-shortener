package com.shortly.common.exception;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import static org.assertj.core.api.Assertions.assertThat;

class ErrorCodeTest {

    @ParameterizedTest
    @EnumSource(ErrorCode.class)
    void 모든_에러코드는_필수_필드를_가진다(ErrorCode errorCode) {
        assertThat(errorCode.getStatus()).isGreaterThanOrEqualTo(400);
        assertThat(errorCode.getCode()).isNotBlank();
        assertThat(errorCode.getMessage()).isNotBlank();
    }

    @Test
    void 에러코드_값_검증() {
        assertThat(ErrorCode.INVALID_URL.getStatus()).isEqualTo(400);
        assertThat(ErrorCode.URL_NOT_FOUND.getStatus()).isEqualTo(404);
        assertThat(ErrorCode.RATE_LIMIT_EXCEEDED.getStatus()).isEqualTo(429);
        assertThat(ErrorCode.INTERNAL_ERROR.getStatus()).isEqualTo(500);
    }
}
