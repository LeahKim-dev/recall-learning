package com.recall.user.domain;

import java.util.List;
import java.util.Optional;

public interface UserRepository {

    User save(User user);

    Optional<User> findById(Long id);

    List<User> findAllById(Iterable<Long> ids);

    Optional<User> findByProviderAndProviderId(Provider provider, String providerId);
}
