package com.example.question_service.domain.normalization;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CompanyNameNormalizerTest {

    @Test
    void stripsLegalSuffixesButKeepsDistinctNames() {
        assertEquals("google", CompanyNameNormalizer.normalize("Google Inc.").slug());
        assertEquals("google", CompanyNameNormalizer.normalize("Google LLC").slug());
        assertEquals("google-cloud", CompanyNameNormalizer.normalize("Google Cloud").slug());
        assertEquals("Google", CompanyNameNormalizer.normalize("Google Inc.").displayName());
    }
}
