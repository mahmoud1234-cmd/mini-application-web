package com.example.mini_application_web.domain;

import java.math.BigDecimal;

public record Entrepreneur(long id, String name, BigDecimal start, BigDecimal mid, BigDecimal end) {
}
