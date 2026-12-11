package com.recall.learning.domain;

import java.util.Optional;

public interface AttemptRepository {

    Attempt save(Attempt attempt);

    Optional<Attempt> findById(Long id);
}
