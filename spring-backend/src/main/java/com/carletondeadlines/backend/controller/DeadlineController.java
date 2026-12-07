package com.carletondeadlines.backend.controller;

import org.springframework.web.bind.annotation.RestController;

import com.carletondeadlines.backend.dto.DeadlineResponse;
import com.carletondeadlines.backend.model.Deadline;
import com.carletondeadlines.backend.repository.DeadlineRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;

import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.List;

import org.bson.types.ObjectId;

@RestController
public class DeadlineController {

    private final DeadlineRepository deadlineRepository;

    public DeadlineController(DeadlineRepository deadlineRepository) {
    this.deadlineRepository = deadlineRepository;
    }
    
    @GetMapping("/")
    public List<DeadlineResponse> getDeadlines(@AuthenticationPrincipal Jwt jwt) {
        String userId = jwt.getClaimAsString("userId");
        var deadlines = deadlineRepository.findByUserId(new ObjectId(userId));

        return deadlines.stream()
                .map(this::toResponse)
                .toList();
    }

    private DeadlineResponse toResponse(Deadline deadline) {
    ZoneId zone = ZoneId.systemDefault();
    LocalDate today = LocalDate.now(zone);
    LocalDate dueDay = deadline.dueDate().atZone(zone).toLocalDate();
    int daysRemaining = (int) ChronoUnit.DAYS.between(today, dueDay) + 1;

    return new DeadlineResponse(
        deadline.id().toHexString(),
        deadline.course(),
        deadline.title(),
        deadline.type(),
        deadline.dueDate().toString(),
        deadline.userId().toHexString(),
        deadline.version(),
        daysRemaining,
        daysRemaining <= 0
    );
}
}