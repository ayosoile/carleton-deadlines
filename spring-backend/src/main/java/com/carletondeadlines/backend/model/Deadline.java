package com.carletondeadlines.backend.model;

import java.time.Instant;

import org.bson.types.ObjectId;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;

@Document(collection = "deadlines")
public record Deadline(
        @Id ObjectId id,
        String course,
        String title,
        String type,
        @Field("due_date") Instant dueDate,
        ObjectId userId,
        @Field("__v") Integer version
) {
}
