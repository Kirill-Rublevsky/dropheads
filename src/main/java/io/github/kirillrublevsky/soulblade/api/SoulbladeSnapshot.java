package io.github.kirillrublevsky.soulblade.api;

import java.time.Instant;
import java.util.UUID;

/** Immutable public view of an authoritative database record. */
public record SoulbladeSnapshot(UUID id, long kills, int level, long revision,
                                UUID creator, String creatorName, Instant createdAt, String status) {}
