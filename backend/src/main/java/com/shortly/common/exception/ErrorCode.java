package com.shortly.common.exception;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum ErrorCode {

    INVALID_URL(400, "INVALID_URL", "유효하지 않은 URL 형식입니다."),
    URL_TOO_LONG(400, "URL_TOO_LONG", "URL은 2048자를 초과할 수 없습니다."),
    INVALID_EXPIRY(400, "INVALID_EXPIRY", "만료일은 1일 이상 365일 이하로 설정해주세요."),
    BLACKLISTED_URL(400, "BLACKLISTED_URL", "차단된 도메인입니다."),
    INVALID_PARAMETER(400, "INVALID_PARAMETER", "잘못된 요청 파라미터입니다."),
    URL_NOT_FOUND(404, "URL_NOT_FOUND", "존재하지 않는 URL입니다."),
    RATE_LIMIT_EXCEEDED(429, "RATE_LIMIT_EXCEEDED", "요청이 너무 많습니다. 잠시 후 다시 시도해주세요."),
    INTERNAL_ERROR(500, "INTERNAL_ERROR", "서버 오류가 발생했습니다.");

    private final int status;
    private final String code;
    private final String message;
}
