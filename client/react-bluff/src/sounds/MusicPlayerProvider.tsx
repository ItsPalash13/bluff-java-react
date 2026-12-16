import {
  createContext,
  useCallback,
  useContext,
  useEffect,
  useMemo,
  useRef,
  useState,
  type ReactNode,
} from 'react'
import { preloadSfx } from './sfx'
import { setSoundEnabled } from './soundGate'

const MUSIC_SRC = `/sounds/music/${encodeURIComponent("Grandpa's Smoke.mp3")}`

type MusicPlayerContextValue = {
  playing: boolean
  toggle: () => void
}

const MusicPlayerContext = createContext<MusicPlayerContextValue | null>(null)

export function useMusicPlayer() {
  const value = useContext(MusicPlayerContext)
  if (!value) {
    throw new Error('useMusicPlayer must be used within MusicPlayerProvider')
  }
  return value
}

/** Owns looping music + the global sound gate for SFX; starts muted. */
export default function MusicPlayerProvider({ children }: { children: ReactNode }) {
  const audioRef = useRef<HTMLAudioElement | null>(null)
  const [playing, setPlaying] = useState(false)

  useEffect(() => {
    setSoundEnabled(playing)
    if (playing) {
      preloadSfx()
    }
  }, [playing])

  useEffect(() => {
    const audio = new Audio(MUSIC_SRC)
    audio.loop = true
    audio.preload = 'auto'
    audio.volume = 0.4
    audioRef.current = audio
    setSoundEnabled(false)
    return () => {
      setSoundEnabled(false)
      audio.pause()
      audio.removeAttribute('src')
      audio.load()
      audioRef.current = null
    }
  }, [])

  const toggle = useCallback(() => {
    const audio = audioRef.current
    if (!audio) {
      return
    }
    if (!audio.paused) {
      audio.pause()
      setPlaying(false)
      return
    }
    void audio
      .play()
      .then(() => setPlaying(true))
      .catch(() => setPlaying(false))
  }, [])

  useEffect(() => {
    const audio = audioRef.current
    if (!audio) {
      return undefined
    }
    const onPlay = () => setPlaying(true)
    const onPause = () => setPlaying(false)
    audio.addEventListener('play', onPlay)
    audio.addEventListener('pause', onPause)
    return () => {
      audio.removeEventListener('play', onPlay)
      audio.removeEventListener('pause', onPause)
    }
  }, [])

  const value = useMemo(() => ({ playing, toggle }), [playing, toggle])

  return <MusicPlayerContext.Provider value={value}>{children}</MusicPlayerContext.Provider>
}
