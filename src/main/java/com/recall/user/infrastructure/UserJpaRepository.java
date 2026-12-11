package com.recall.user.infrastructure;

import com.recall.user.domain.User;
import com.recall.user.domain.UserRepository;
import org.springframework.data.jpa.repository.JpaRepository;

interface UserJpaRepository extends JpaRepository<User, Long>, UserRepository {
}
