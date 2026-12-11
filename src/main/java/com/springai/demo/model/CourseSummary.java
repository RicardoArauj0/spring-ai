package com.springai.demo.model;

import java.util.List;

public record CourseSummary (
    String title,
    String level,
    List<String> learningObjectives,
    int estimatedHoursToComplete
) {}
