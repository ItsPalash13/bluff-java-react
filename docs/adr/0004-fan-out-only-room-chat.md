# Room feed is fan-out only for v1

We want light table talk and system notices in the room UI without a messaging product yet. We chose Approach A in [feed/docs/storage-approaches.md](../server/spring-bluff/src/main/java/com/palashvishwas/games/spring_bluff/feed/docs/storage-approaches.md): inbound command (STOMP SEND preferred; HTTP POST kept as a second adapter) + STOMP `FEED_ITEM_ADDED` / `FEED_SYSTEM_ITEM` fan-out, no server retention; the React client holds items for the open session. See [feed/docs/adapters.md](../server/spring-bluff/src/main/java/com/palashvishwas/games/spring_bluff/feed/docs/adapters.md). In-memory buffers and persisted stores remain documented alternatives when history or multi-instance feed is required.

(Formerly titled “room chat”; the module and UI label are now **Feed**.)
