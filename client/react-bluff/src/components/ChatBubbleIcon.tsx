import type { SvgIconProps } from '@mui/material/SvgIcon'
import SvgIcon from '@mui/material/SvgIcon'

/** Outline chat bubble with three dots — matches the compose FAB art. */
export default function ChatBubbleIcon(props: SvgIconProps) {
  return (
    <SvgIcon viewBox="0 0 24 24" {...props}>
      <path
        d="M5 4.5h14c1.4 0 2.5 1.1 2.5 2.5v8c0 1.4-1.1 2.5-2.5 2.5H10.2L6.8 20.6c-.45.35-1.1.03-1.1-.5V17.5H5c-1.4 0-2.5-1.1-2.5-2.5v-8C2.5 5.6 3.6 4.5 5 4.5z"
        fill="none"
        stroke="currentColor"
        strokeWidth="1.8"
        strokeLinejoin="round"
      />
      <circle cx="8.2" cy="11" r="1.15" fill="currentColor" />
      <circle cx="12" cy="11" r="1.15" fill="currentColor" />
      <circle cx="15.8" cy="11" r="1.15" fill="currentColor" />
    </SvgIcon>
  )
}
