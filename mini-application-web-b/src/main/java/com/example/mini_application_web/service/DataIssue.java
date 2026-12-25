package com.example.mini_application_web.service;

public record DataIssue(IssueType type, Severity severity, String message) {
}
