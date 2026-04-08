package com.shortly.common.dto;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ApiResponseTest {

    @Test
    void success_데이터만() {
        ApiResponse<String> response = ApiResponse.success("test");

        assertThat(response.isSuccess()).isTrue();
        assertThat(response.getData()).isEqualTo("test");
        assertThat(response.getErrorCode()).isNull();
        assertThat(response.getMessage()).isNull();
    }

    @Test
    void success_데이터와_메시지() {
        ApiResponse<String> response = ApiResponse.success("test", "완료");

        assertThat(response.isSuccess()).isTrue();
        assertThat(response.getData()).isEqualTo("test");
        assertThat(response.getMessage()).isEqualTo("완료");
        assertThat(response.getErrorCode()).isNull();
    }

    @Test
    void error_에러코드와_메시지() {
        ApiResponse<Void> response = ApiResponse.error("INVALID_URL", "유효하지 않은 URL 형식입니다.");

        assertThat(response.isSuccess()).isFalse();
        assertThat(response.getData()).isNull();
        assertThat(response.getErrorCode()).isEqualTo("INVALID_URL");
        assertThat(response.getMessage()).isEqualTo("유효하지 않은 URL 형식입니다.");
    }
}
