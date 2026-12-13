# Bluff

Language for the Bluff multiplayer card game platform (lobby, accounts, access).

## Language

**Actor**:
Whoever is performing an action in the system: a registered **User** or an **anonymous visitor**.
_Avoid_: Principal (Spring term), account, player (when you mean the global identity)

**Anonymous visitor**:
A person with no account, identified by a server-issued anonymous id that lasts for one browser session.
_Avoid_: Guest user, temporary user, fake user

**User**:
A person with an account who can sign in.
_Avoid_: Account (when you mean the person), player (when you mean the global identity)

**Room**:
A lobby space people enter before or during a game, identified by a **Room code**.
_Avoid_: Lobby (UI term), table

**Room code**:
The public identifier of a **Room** used for display, join, and the client URL (`/{code}`). Six characters from lowercase letters and digits.
_Avoid_: Room name, title

**Permission**:
A named capability (for example `LOCK_ROOM`) granted through **Role** assignments.
_Avoid_: Spring `ROLE_*` as the product vocabulary

**Role**:
A named grant set in the permission catalog. May be global (**Global role**) or used as a **Room membership role**.
_Avoid_: Authority (Spring term) as the domain word

**Global role**:
A **Role** that grants **Permissions** for the whole system. Assigned to a **User**, or implied by **Actor** kind for an **anonymous visitor** (for example `USER`, `SUPER_ADMIN`, `ANONYMOUS`).

**Room membership role**:
A **Role** an **Actor** holds only inside a specific **Room** (for example `PLAYER`, `ROOM_ADMIN`, `SPECTATOR`).

**Card**:
A single playing card identified by a **Rank** and a **Suit**.
_Avoid_: Tile, token

**Rank**:
The face value of a **Card** (Ace through King).
_Avoid_: Value, number (when you mean the named face)

**Suit**:
One of Clubs, Diamonds, Hearts, or Spades on a **Card**.

**Deck**:
An ordered pile of **Cards**, with a defined top used for dealing and drawing.
_Avoid_: Stack (when you mean the full pile), shoe

**Winner**:
A player in finish order: emptied-hand settlements first, then any last remaining player when the game ends.
_Avoid_: Eliminated (implies loss), finisher

**Pending empty**:
A player who has just emptied their hand while their play is still top of the pile; not yet a **Winner**.
_Avoid_: Queue (when you mean this provisional seat), provisional winner

**Game end**:
When fewer than two players remain in play: the last remaining player is added to the **Winner** list, the list is final, and the room admin may restart with online non-spectators.
_Avoid_: Abort (for a normal finish), finished room

**Lead shortcut**:
When the **Lead** opens a new round holding at most four cards of one **Rank**, they become a **Winner** without playing.
_Avoid_: Auto-play, force win

**Room idle TTL**:
How long a **Room** may sit without meaningful activity (join, leave, lock, feed, game) before the system closes it.
_Avoid_: Game turn timeout (different clock)

**Room feed**:
Ordered live items for a **Room**: user messages and system notices. The client decides how to render them (chat panel, log, toasts).
_Avoid_: Chat (UI label only), notifications (implies one-way alerts)
