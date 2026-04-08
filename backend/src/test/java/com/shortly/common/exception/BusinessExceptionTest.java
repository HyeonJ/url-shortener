package com.shortly.common.exception;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class BusinessExceptionTest {

    @Test
    void 기본_메시지_사용() {
        BusinessException ex = new BusinessException(ErrorCode.URL_NOT_FOUND);

        assertThat(ex.getErrorCode()).isEqualTo(ErrorCode.URL_NOT_FOUND);
        assertThat(ex.getMessage()).isEqualTo("존재하지 않는 URL입니다.");
    }

    @Test
    void 커스텀_메시지_사용() {
        BusinessException ex = new BusinessException(ErrorCode.INVALID_URL, "커스텀 에러 메시지");

        assertThat(ex.getErrorCode()).isEqualTo(ErrorCode.INVALID_URL);
        assertThat(ex.getMessage()).isEqualTo("커스텀 에러 메시지");
    }
}
