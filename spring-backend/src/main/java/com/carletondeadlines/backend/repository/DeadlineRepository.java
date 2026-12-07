package com.carletondeadlines.backend.repository;

import com.carletondeadlines.backend.model.Deadline;

import java.util.List;

import org.bson.types.ObjectId;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface DeadlineRepository extends MongoRepository<Deadline, ObjectId> {
    List<Deadline> findByUserId(ObjectId userId);
    long deleteByIdAndUserId(ObjectId id, ObjectId userId);
}