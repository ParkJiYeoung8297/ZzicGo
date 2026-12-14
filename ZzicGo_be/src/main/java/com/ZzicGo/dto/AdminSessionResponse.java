package com.ZzicGo.dto;

public record AdminSessionResponse(boolean approved, String csrfHeaderName, String csrfToken) {
}
