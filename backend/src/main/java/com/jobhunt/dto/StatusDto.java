package com.jobhunt.dto;

import java.util.List;

// Tells the page what is set up, so it can show a helpful note instead of a failed search.
public record StatusDto(boolean geminiReady, String model, List<String> sources) {}
