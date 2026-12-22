package uz.miramarket.common.exception;

import java.util.Map;

public record ValidationErrorDTO(String code, Map<String, String> fields) {}
