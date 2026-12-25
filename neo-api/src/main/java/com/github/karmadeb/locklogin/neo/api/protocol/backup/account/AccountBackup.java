package com.github.karmadeb.locklogin.neo.api.protocol.backup.account;

import com.github.karmadeb.locklogin.neo.api.NamespacedIdentity;
import com.github.karmadeb.locklogin.neo.api.protocol.backup.capable.BackedUp;
import io.github.milkdrinkers.javasemver.Version;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * The account backup is a read-only interface
 * @param version the account version
 * @param uuid the account uuid
 * @param username the account username
 * @param secrets the account secrets
 * @param lastDisconnectAt the account last disconnect at
 * @param lastSeenAt the account last seen at
 * @param firstSeenAt the account first seen at
 * @param registeredAt the account registered at
 */
public record AccountBackup(Version version,
							UUID uuid,
							String username,
							Map<NamespacedIdentity, String> secrets,
							Optional<LocalDateTime> lastDisconnectAt,
							LocalDateTime lastSeenAt,
							LocalDateTime firstSeenAt,
							Optional<LocalDateTime> registeredAt) implements BackedUp {
}
