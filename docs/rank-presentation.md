# Rank presentation

`CatalogService.effectiveRanks(player)` resolves active assigned ranks using descending group priority, then descending rank tier, with deterministic group/key tie-breakers. Missing or mismatched definitions are ignored. This is presentation logic, not permission enforcement.

- `highestRank()` returns the highest effective rank.
- `effectiveNameColor()` returns that rank's configured `visuals.username.color`, if present.
- `prefixRank()` and `prefix()` return the highest effective rank with a nonblank `visuals.tag.segments` tag. They may fall back to a lower-ranked tagged assignment if the highest rank has no tag.

Paper chat and staff chat render the literal, independently colored tag segments, a white Minecraft username, and the message. The normal Paper chat renderer retains the existing moderation and message delivery pipeline.

Paper applies tab names per listed player via `Player#playerListName(Component)`, not scoreboard teams or synthetic tab entries. Updates run on the server thread. The runtime resolves on join and reconciles online players every 30 seconds using fresh player data and the existing catalog cache. Each player has at most one in-flight reconciliation; unchanged names do not generate updates. No-prefix players are left unchanged, and removal restores the previous name if still owned by Inferris. Vanish visibility is handled independently by Paper's existing visibility runtime. Rank assignment changes on another process are eventually reflected through reconciliation; catalog changes follow the configured catalog cache TTL. The same display name is used for all viewers who can see that player, not a custom viewer-specific list.
