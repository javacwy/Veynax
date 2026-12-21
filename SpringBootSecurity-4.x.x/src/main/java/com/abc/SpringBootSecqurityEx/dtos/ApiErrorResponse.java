package com.abc.SpringBootSecqurityEx.dtos;

import java.util.List;
import java.util.Map;

/** Common API error shape with compatibility fields used by existing clients. */
public record ApiErrorResponse(
        boolean success,
        int status,
        int status_code,
        String code,
        String error,
        String message,
        List<String> errors,
        String reason,
        List<Object> data,
        String path,
        String timestamp,
        Map<String, List<String>> fieldErrors) {

    public static ApiErrorResponse of(int status, String code, String error, String message,
                                      List<String> errors, String path,
                                      Map<String, List<String>> fieldErrors) {
        return new ApiErrorResponse(false, status, status, code, error, message,
                errors == null ? List.of() : List.copyOf(errors), message, List.of(), path,
                java.time.Instant.now().toString(), fieldErrors == null ? Map.of() : Map.copyOf(fieldErrors));
    }
}
