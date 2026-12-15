export type ActorType = string

export type Actor = {
  type: ActorType
  id: string
}

export type ActorRef = {
  actorType: ActorType
  actorId: string
}

export type User = {
  name: string
  email: string
}

export type RoomMember = {
  actorType: ActorType
  actorId: string
  displayName?: string | null
  avatarImageId?: string | null
  role: string
  online?: boolean
}

export type Room = {
  code: string
  revision?: number
  locked?: boolean
  admin?: boolean
  members?: RoomMember[]
}

export type PlayingCard = {
  rank: string
  suit: string
}

export type GamePlayer = {
  actorType: ActorType
  actorId: string
  displayName?: string | null
  avatarImageId?: string | null
  status?: string
  cardCount?: number
}

export type Game = {
  status?: string
  roundStatus?: string
  declaredRank?: string | null
  pileCardCount?: number
  lastPlayCardCount?: number
  outOfPlayCount?: number
  actionDeadlineAt?: string | null
  /** Server-computed seconds left when the payload was sent; prefer over device clock vs deadline. */
  remainingActionSeconds?: number | null
  turnTimeoutSeconds?: number | null
  revision?: number
  lead?: ActorRef | null
  currentPlayer?: ActorRef | null
  lastPlayActor?: ActorRef | null
  pendingEmptyActor?: ActorRef | null
  winners?: ActorRef[]
  players?: GamePlayer[]
}

export type GamePayload = {
  game?: Game | null
  hand?: PlayingCard[]
}

export type FeedItem = {
  id: string
  roomCode?: string
  kind?: string
  actorType?: ActorType
  actorId?: string
  displayName?: string | null
  text?: string
  createdAt?: string
}

export type RoomEvent = {
  type: string
  roomCode?: string
  revision?: number
  room?: Room
  reason?: string
  messageId?: string
  kind?: string
  actorType?: ActorType
  actorId?: string
  displayName?: string | null
  text?: string
  createdAt?: string
  member?: RoomMember
  /** New room admin on ADMIN_CHANGED (actor identity, not a viewer boolean). */
  admin?: RoomMember | null
  game?: Game
  /** Challenger (or other primary actor) on game events. */
  subject?: ActorRef | null
  /** Last player on GAME_CHALLENGED. */
  related?: ActorRef | null
  /** Revealed last-play cards on GAME_CHALLENGED. */
  cards?: PlayingCard[] | null
}

export type SocketStatus =
  | 'idle'
  | 'connecting'
  | 'connected'
  | 'disconnected'
  | 'reconnecting'
  | 'error'
  | 'failed'

export type AuthCredentials = {
  email: string
  password: string
}

export type SignupInput = AuthCredentials & {
  name: string
}
