# Direct messages

Velocity owns the direct-message commands; Paper does not participate in delivery. The API is authoritative for sender identity, recipient availability, moderation, friendship preferences and ignores. Commands use the authenticated Minecraft session and resolve exact usernames or internal player IDs. They deliberately do not tab-complete online players.

- `/msg <player> <message>` (aliases `/m`, `/tell`, `/w`).
- `/reply <message>` (alias `/r`) uses the API's last acknowledged correspondent, shared across proxies.
- `/messages` displays clickable privacy settings; `/messages everyone|friends|nobody` sets the policy.
- `/ignore <player>`, `/unignore <player>`, and `/messages ignores [page]` manage persistent ignores.

Each send has a unique producer ID. Redis notifications contain only the message ID and routing identity. Only the destination proxy with the connected recipient's current session claims the content, checks that the same player connection is still active, displays it privately, and acknowledges the API. The API confirms delivery to the sender only after acknowledgement. A lost notification, disconnect or transport failure may leave a persisted record with unconfirmed delivery; there is no offline mailbox or read receipt. A moderation-blocked message is never displayed. Message text is rendered literally, not interpreted as formatting, and no private content or raw API error body is written to plugin diagnostic logs.

All proxies must use the same API and Redis deployment and distinct registered proxy server identities. The existing Redis subscription mechanism is best effort; reconnecting to the network or restarting a proxy may be necessary after a Redis subscription failure. The API's expiry and single-claim behavior prevent stale notifications from becoming an offline message queue.
