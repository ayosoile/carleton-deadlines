package com.carletondeadlines.backend.controller;

import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.RestController;
import com.carletondeadlines.backend.dto.DeadlineResponse;
import com.carletondeadlines.backend.model.Deadline;
import com.carletondeadlines.backend.repository.DeadlineRepository;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import org.bson.types.ObjectId;
import java.time.ZoneOffset;
import com.carletondeadlines.backend.dto.CreateDeadlineRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.data.mongodb.core.FindAndModifyOptions;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;

@RestController
public class DeadlineController {

    private final DeadlineRepository deadlineRepository;
    private final MongoTemplate mongoTemplate;

    public DeadlineController(DeadlineRepository deadlineRepository, MongoTemplate mongoTemplate) {
        this.deadlineRepository = deadlineRepository;
        this.mongoTemplate = mongoTemplate;
    }
    
    @GetMapping("/")
    public List<DeadlineResponse> getDeadlines(@AuthenticationPrincipal Jwt jwt) {
        String userId = jwt.getClaimAsString("userId");
        var deadlines = deadlineRepository.findByUserId(new ObjectId(userId));

        return deadlines.stream()
                .map(this::toResponse)
                .toList();
    }
    @PostMapping("/")
    @ResponseStatus(HttpStatus.CREATED)
    public DeadlineResponse createDeadline(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody CreateDeadlineRequest request) {
        var ownerId = new ObjectId(jwt.getClaimAsString("userId"));
        var dueDate = LocalDate.parse(request.due_date())
                .atStartOfDay(ZoneOffset.UTC)
                .toInstant();

        var deadline = new Deadline(
                null, request.course(), request.title(), request.type(),
                dueDate, ownerId, 0);

        return toResponse(deadlineRepository.insert(deadline));
    }

    @PutMapping("/{id}")
    public ResponseEntity<?> updateDeadline(
            @PathVariable("id") String id,
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody CreateDeadlineRequest request) {
        var ownerId = new ObjectId(jwt.getClaimAsString("userId"));
        var query = Query.query(Criteria.where("_id").is(new ObjectId(id))
                .and("userId").is(ownerId));

        var dueDate = LocalDate.parse(request.due_date())
                .atStartOfDay(ZoneOffset.UTC)
                .toInstant();

        var changes = new Update()
                .set("course", request.course())
                .set("title", request.title())
                .set("type", request.type())
                .set("due_date", dueDate);

        var updated = mongoTemplate.findAndModify(
                query, changes, FindAndModifyOptions.options().returnNew(true), Deadline.class);

        if (updated == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("message", "Deadline not found"));
        }

        return ResponseEntity.ok(toResponse(updated));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Map<String, String>> deleteDeadline(
            @PathVariable("id") String id,
            @AuthenticationPrincipal Jwt jwt) {
        var ownerId = new ObjectId(jwt.getClaimAsString("userId"));
        long deleted = deadlineRepository.deleteByIdAndUserId(new ObjectId(id), ownerId);

        if (deleted == 0) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("message", "Deadline not found"));
        }

        return ResponseEntity.ok(Map.of("message", "Successfully deleted"));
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
