package uz.miramarket.common.exception;

public record ErrorResponseDTO(int code, String message, String requestURI) {}
