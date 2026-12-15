import { createTheme } from '@mui/material/styles'

const theme = createTheme({
  palette: {
    mode: 'light',
    primary: {
      main: '#1f6b4a',
      contrastText: '#f6f1e7',
    },
    secondary: {
      main: '#3d5248',
      contrastText: '#f6f1e7',
    },
    error: {
      main: '#9b2c2c',
    },
    background: {
      default: '#143028',
      paper: '#f6f1e7',
    },
    text: {
      primary: '#1c1915',
      secondary: '#6b6358',
    },
    divider: '#e4d8c4',
  },
  typography: {
    fontFamily: '"Segoe UI", sans-serif',
    h1: {
      fontFamily: 'Georgia, "Times New Roman", serif',
      fontSize: '2rem',
      fontWeight: 600,
    },
    h4: {
      fontFamily: 'Georgia, "Times New Roman", serif',
      fontWeight: 600,
    },
    overline: {
      color: '#8a6a2f',
      fontSize: '0.8rem',
      fontWeight: 700,
      letterSpacing: '0.14em',
      lineHeight: 1.5,
    },
    button: {
      fontWeight: 700,
      textTransform: 'none',
    },
  },
  shape: {
    borderRadius: 10,
  },
  components: {
    MuiCssBaseline: {
      styleOverrides: {
        body: {
          minHeight: 'var(--app-height, 100dvh)',
        },
      },
    },
    MuiPaper: {
      styleOverrides: {
        root: {
          backgroundImage: 'none',
        },
      },
      defaultProps: {
        elevation: 0,
      },
    },
    MuiButton: {
      styleOverrides: {
        root: {
          borderRadius: 8,
          fontWeight: 700,
        },
      },
    },
    MuiTextField: {
      defaultProps: {
        fullWidth: true,
        size: 'small',
      },
    },
    MuiOutlinedInput: {
      styleOverrides: {
        root: {
          backgroundColor: '#fffdf8',
        },
      },
    },
    MuiLink: {
      styleOverrides: {
        root: {
          fontWeight: 700,
        },
      },
    },
  },
})

export default theme
