package com.recall.user.infrastructure;

import com.recall.user.domain.RefreshToken;
import com.recall.user.domain.RefreshTokenRepository;
import org.springframework.data.jpa.repository.JpaRepository;

interface RefreshTokenJpaRepository extends JpaRepository<RefreshToken, Long>, RefreshTokenRepository {
}
