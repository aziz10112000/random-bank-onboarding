package com.randombank.onboarding.security;

import com.randombank.onboarding.exception.InvalidCredentialsException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpHeaders;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class JwtAuthInterceptorTest {

    @Mock
    private JwtService jwtService;

    @InjectMocks
    private JwtAuthInterceptor interceptor;

    @Test
    void preHandle_validToken_setsAuthenticatedUsernameAttribute() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader(HttpHeaders.AUTHORIZATION, "Bearer valid.jwt.token");
        when(jwtService.validateAndExtractUsername("Bearer valid.jwt.token")).thenReturn("jandevries");

        boolean allowed = interceptor.preHandle(request, new MockHttpServletResponse(), new Object());

        assertThat(allowed).isTrue();
        assertThat(request.getAttribute(JwtAuthInterceptor.AUTHENTICATED_USERNAME_ATTR)).isEqualTo("jandevries");
    }

    @Test
    void preHandle_invalidToken_propagatesException() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        when(jwtService.validateAndExtractUsername(null)).thenThrow(new InvalidCredentialsException("Missing header"));

        assertThatThrownBy(() -> interceptor.preHandle(request, new MockHttpServletResponse(), new Object()))
                .isInstanceOf(InvalidCredentialsException.class);
    }
}