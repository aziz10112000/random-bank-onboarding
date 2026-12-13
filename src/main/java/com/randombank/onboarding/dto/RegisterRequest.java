package com.randombank.onboarding.dto;

import com.randombank.onboarding.validation.MinimumAge;
import javax.validation.Valid;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Past;
import javax.validation.constraints.Size;
import java.time.LocalDate;

public record RegisterRequest(
        @NotBlank(message = "Full name is required")
        String name,

        @NotBlank(message = "Username is required")
        @Size(min = 4, max = 30, message = "Username must be between 4 and 30 characters")
        String username,

        @NotNull(message = "Date of birth is required")
        @Past(message = "Date of birth must be in the past")
        @MinimumAge(value = 18, message = "Customer must be at least 18 years old")
        LocalDate dateOfBirth,

        @NotNull(message = "Address is required")
        @Valid
        AddressDto address
) {
    public record AddressDto(
            @NotBlank(message = "Street is required") String street,
            @NotBlank(message = "City is required") String city,
            @NotBlank(message = "Postal code is required") String postalCode,
            @NotBlank(message = "Country code is required") String countryCode
    ) {}
}