package uz.miramarket.miramarket.common.exception.dto;

public record ErrorResponseDTO(int code, String message, String requestURI) {}
