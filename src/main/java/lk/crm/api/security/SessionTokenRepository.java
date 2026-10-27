package lk.crm.api.security;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface SessionTokenRepository extends JpaRepository<SessionToken, UUID> {
    Optional<SessionToken> findByTokenHashAndRevokedAtIsNullAndExpiresAtAfter(String tokenHash, Instant now);
    Optional<SessionToken> findByTokenHash(String tokenHash);
    List<SessionToken> findAllByUserIdAndRevokedAtIsNull(UUID userId);
}
