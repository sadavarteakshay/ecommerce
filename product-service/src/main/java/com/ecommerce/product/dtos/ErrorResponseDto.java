package com.ecommerce.product.dtos;

import java.time.Instant;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ErrorResponseDto {
    private Instant timestamp;
    private int status;
    private String error;
    private String message;

    public static ErrorResponseDto of(int status, String error, String message) {
        return new ErrorResponseDto(Instant.now(), status, error, message);
    }
}
