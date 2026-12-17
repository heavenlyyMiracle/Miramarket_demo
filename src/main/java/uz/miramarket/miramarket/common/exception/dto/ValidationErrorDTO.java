package uz.miramarket.miramarket.common.exception.dto;

import java.util.Map;

public record ValidationErrorDTO(String code, Map<String, String> fields) {}
