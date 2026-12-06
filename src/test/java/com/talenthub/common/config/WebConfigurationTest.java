package com.talenthub.common.config;

import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableHandlerMethodArgumentResolver;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.context.request.ServletWebRequest;
import org.springframework.web.method.support.ModelAndViewContainer;

import java.lang.reflect.Method;

import static org.junit.jupiter.api.Assertions.assertEquals;

class WebConfigurationTest {

    private final WebConfiguration configuration = new WebConfiguration();

    @Test
    void shouldUseDefaultPageSizeWhenPaginationParametersAreMissing()
            throws Exception {

        Pageable pageable = resolvePageable(null, null);

        assertEquals(0, pageable.getPageNumber());
        assertEquals(20, pageable.getPageSize());
    }

    @Test
    void shouldRespectRequestedPageAndSizeWithinLimit()
            throws Exception {

        Pageable pageable = resolvePageable("2", "50");

        assertEquals(2, pageable.getPageNumber());
        assertEquals(50, pageable.getPageSize());
    }

    @Test
    void shouldCapRequestedPageSizeAt100()
            throws Exception {

        Pageable pageable = resolvePageable("0", "1000");

        assertEquals(0, pageable.getPageNumber());
        assertEquals(100, pageable.getPageSize());
    }

    @Test
    void shouldUseDefaultPageSizeForInvalidPaginationValues()
            throws Exception {

        Pageable pageable = resolvePageable("-1", "invalid");

        assertEquals(0, pageable.getPageNumber());
        assertEquals(20, pageable.getPageSize());
    }

    private Pageable resolvePageable(String page, String size)
            throws Exception {

        PageableHandlerMethodArgumentResolver resolver =
                new PageableHandlerMethodArgumentResolver();

        configuration.pageableResolverCustomizer().customize(resolver);

        MockHttpServletRequest request = new MockHttpServletRequest();

        if (page != null) {
            request.addParameter("page", page);
        }

        if (size != null) {
            request.addParameter("size", size);
        }

        Method method = PageableTestController.class.getDeclaredMethod(
                "list", Pageable.class
        );

        return resolver.resolveArgument(
                new org.springframework.core.MethodParameter(method, 0),
                new ModelAndViewContainer(),
                new ServletWebRequest(request),
                null
        );
    }

    static class PageableTestController {
        void list(Pageable pageable) {
        }
    }
}
