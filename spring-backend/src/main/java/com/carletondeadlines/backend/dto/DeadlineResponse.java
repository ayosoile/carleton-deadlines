package com.carletondeadlines.backend.dto;

public record DeadlineResponse(
    String _id,
    String course,
    String title,
    String type,
    String due_date,
    String userId,
    Integer __v,
    int daysRemaining,
    boolean overdue
) {}