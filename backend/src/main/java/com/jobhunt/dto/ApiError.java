package com.jobhunt.dto;

public record ApiError(int status, String error, String message) {}
