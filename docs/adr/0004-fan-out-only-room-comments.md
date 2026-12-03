# Room comments are fan-out only for v1

We want light table talk in the room UI without a chat product yet. We chose Approach A in [comment/docs/storage-approaches.md](../server/spring-bluff/src/main/java/com/palashvishwas/games/spring_bluff/comment/docs/storage-approaches.md): HTTP post + STOMP `COMMENT_ADDED`, no server retention; the React client holds messages for the open session. In-memory buffers and persisted stores remain documented alternatives when history or multi-instance chat is required.
