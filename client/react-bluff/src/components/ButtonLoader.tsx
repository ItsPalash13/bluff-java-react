import CircularProgress from '@mui/material/CircularProgress'

type ButtonLoaderProps = {
  /** Pixel diameter; default fits normal contained buttons. */
  size?: number
}

/** Compact spinner for pending button labels (replaces “…” / “Creating…”). */
export default function ButtonLoader({ size = 18 }: ButtonLoaderProps) {
  return <CircularProgress size={size} thickness={5} color="inherit" aria-label="Loading" />
}
