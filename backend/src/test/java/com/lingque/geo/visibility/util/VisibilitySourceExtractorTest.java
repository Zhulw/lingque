package com.lingque.geo.visibility.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class VisibilitySourceExtractorTest {

    private final VisibilitySourceExtractor extractor = new VisibilitySourceExtractor();

    @Test
    void extractsDeduplicatesAndNormalizesSources() {
        List<VisibilitySourceExtractor.ExtractedSource> sources = extractor.extract(
                "参考 https://Example.com/a?q=1。另见 https://example.com/a?q=1 和 http://news.example.org/report。",
                "https://example.com"
        );

        assertEquals(2, sources.size());
        assertEquals("https://example.com/a?q=1", sources.get(0).normalizedUrl());
        assertTrue(sources.get(0).owned());
        assertFalse(sources.get(1).owned());
    }

    @Test
    void recognizesOwnedSubdomainsAndIgnoresMalformedUrls() {
        List<VisibilitySourceExtractor.ExtractedSource> sources = extractor.extract(
                "官网 https://docs.example.com/guide，错误链接 https://。",
                "example.com"
        );

        assertEquals(1, sources.size());
        assertTrue(sources.get(0).owned());
        assertEquals("docs.example.com", sources.get(0).domain());
    }
}
