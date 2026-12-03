# Player vanish

Paper and Velocity share the same persistent player vanish state, owned by the
Inferris API. The generated client provides GET /players/vanished and POST
/players/{playerId}/vanish and /unvanish. The VANISHED flag is a derived
projection, not an assignable flag.

- `/vanish on` explicitly enters vanish (requires existing Inferris staff authorization).
- `/vanish off` explicitly leaves vanish (available to the player even if their staff
  status was removed).
- `/vanish status` queries the current API state without changing it. Bare `/vanish` shows usage only.
- Paper hides vanished players from other players using plugin-scoped Bukkit
  visibility, and suppresses their join/quit announcements. Grant
  inferris.vanish.see through the permission system to viewers who should see
  vanished players. The permission defaults to false.
- Paper and Velocity exclude vanished players from public server-list counts
  and samples. Internal heartbeat/session data is intentionally unchanged.
- Both platforms subscribe to player.events and treat vanish.changed as an
  invalidation. They fetch the authoritative snapshot at startup, on login,
  on notification and every five seconds; a missed Redis event is therefore
  recoverable. Reads are serialized and concurrent refresh requests coalesce.
- Before the first successful snapshot, public presence is hidden; after a
  failed refresh the last successful snapshot is retained until reconciliation
  succeeds. Redis delivery and reconciliation are eventually consistent.

Vanish is not an access-control mechanism or a guarantee of invisibility to
other plugins or administrative tools. Explicit chat, player lookup, gameplay
interactions, and third-party integrations may still reveal presence. No
inventory, game mode, collision, flight, or other gameplay state is changed.
