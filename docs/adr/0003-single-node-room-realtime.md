# Room realtime stays single-node for now

We ship room presence, grace timers, and STOMP fan-out in-process (SimpleBroker + JVM-local presence) so create/join/reconnect works with one Spring instance and no shared message bus. Room/membership *data* can already move via `bluff.room.store=memory|persistence|redis`, but online/grace/broker state does not. Horizontal scale is deferred; see [room-horizontal-scaling.md](../room-horizontal-scaling.md) for blockers, port gaps, and a later checklist.
