package com.randombank.onboarding.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.randombank.onboarding.dto.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.LocalDate;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class OnboardingIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @BeforeEach
    void resetRateLimitWindow() throws InterruptedException {
        Thread.sleep(1050); // Ensure clean 1-second sliding window per test
    }

    @Test
    void fullOnboardingFlow_registerLoginAndOverview_succeeds() throws Exception {
        RegisterRequest registerReq = buildRegisterRequest("Jan de Vries", "jandevries", LocalDate.of(1995, 6, 15), "NL");

        MvcResult regResult = mockMvc.perform(post("/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(registerReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.username").value("jandevries"))
                .andExpect(jsonPath("$.defaultPassword").isNotEmpty())
                .andReturn();

        RegisterResponse regResponse = objectMapper.readValue(
                regResult.getResponse().getContentAsString(), RegisterResponse.class);

        Thread.sleep(1050);

        LoginRequest loginReq = new LoginRequest();
        loginReq.setUsername("jandevries");
        loginReq.setPassword(regResponse.getDefaultPassword());

        MvcResult loginResult = mockMvc.perform(post("/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(loginReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andReturn();

        LoginResponse loginResponse = objectMapper.readValue(
                loginResult.getResponse().getContentAsString(), LoginResponse.class);

        Thread.sleep(1050);

        mockMvc.perform(get("/overview")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + loginResponse.getAccessToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accountNumber", matchesPattern("^NL\\d{2}RNDB\\d{10}$")))
                .andExpect(jsonPath("$.accountType").value("CURRENT"))
                .andExpect(jsonPath("$.balance").value(0.0))
                .andExpect(jsonPath("$.currency").value("EUR"));
    }

    @Test
    void register_disallowedCountry_returns403StandardError() throws Exception {
        RegisterRequest req = buildRegisterRequest("Hans Mueller", "hansmueller", LocalDate.of(1990, 5, 10), "DE");

        mockMvc.perform(post("/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.error").value("Country Not Supported"))
                .andExpect(jsonPath("$.path").value("/register"));
    }

    @Test
    void register_underageCustomer_returns400StandardError() throws Exception {
        RegisterRequest req = buildRegisterRequest("Emma Jansen", "emmajansen", LocalDate.now().minusYears(17), "NL");

        mockMvc.perform(post("/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Age Requirement Not Met"));
    }

    @Test
    void register_invalidInputCharacters_returns400ValidationDetails() throws Exception {
        RegisterRequest req = buildRegisterRequest("Invalid@Name123", "ab", LocalDate.of(1990, 1, 1), "NL");

        mockMvc.perform(post("/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.details", not(empty())));
    }

    @Test
    void rateLimiter_exceedingTwoRequestsPerSecond_returns429StandardError() throws Exception {
        mockMvc.perform(get("/overview")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/overview")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/overview"))
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.status").value(429))
                .andExpect(jsonPath("$.error").value("Rate Limit Exceeded"));
    }

    private RegisterRequest buildRegisterRequest(String name, String username, LocalDate dob, String countryCode) {
        AddressDto address = new AddressDto();
        address.setStreet("Keizersgracht 120");
        address.setCity("Amsterdam");
        address.setPostalCode("1015 CW");
        address.setCountryCode(countryCode);

        RegisterRequest req = new RegisterRequest();
        req.setName(name);
        req.setUsername(username);
        req.setDateOfBirth(dob);
        req.setAddress(address);
        return req;
    }
}