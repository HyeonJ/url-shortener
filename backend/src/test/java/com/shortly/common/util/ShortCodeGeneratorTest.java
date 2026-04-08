package com.shortly.common.util;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;

class ShortCodeGeneratorTest {

    private final ShortCodeGenerator generator = new ShortCodeGenerator();
    private static final Pattern BASE62_PATTERN = Pattern.compile("^[a-zA-Z0-9]{7}$");

    @Test
    void 생성된_코드는_7자_Base62_형식이다() {
        for (int i = 0; i < 100; i++) {
            String code = generator.generate();
            assertThat(code).matches(BASE62_PATTERN.pattern());
        }
    }

    @Test
    void 만건_생성_시_중복이_없다() {
        int count = 10_000;
        Set<String> codes = new HashSet<>();

        for (int i = 0; i < count; i++) {
            codes.add(generator.generate());
        }

        assertThat(codes).hasSize(count);
    }

    @Test
    void 만건_모두_정규식에_매칭된다() {
        int count = 10_000;
        for (int i = 0; i < count; i++) {
            String code = generator.generate();
            assertThat(code).matches(BASE62_PATTERN.pattern());
        }
    }
}
