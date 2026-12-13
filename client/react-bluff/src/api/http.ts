import { apiBaseUrl } from '../config'

export class ApiError extends Error {
  status: number

  constructor(message: string, status: number) {
    super(message)
    this.name = 'ApiError'
    this.status = status
  }
}

type ApiBody = {
  message?: string
} | null

async function readBody(response: Response): Promise<ApiBody> {
  const text = await response.text()
  if (!text) {
    return null
  }
  try {
    return JSON.parse(text) as ApiBody
  } catch {
    return null
  }
}

export async function api<T = unknown>(path: string, options: RequestInit = {}): Promise<T> {
  const response = await fetch(`${apiBaseUrl}${path}`, {
    ...options,
    credentials: 'include',
  })
  const body = await readBody(response)
  if (!response.ok) {
    throw new ApiError(body?.message || 'Something went wrong', response.status)
  }
  return body as T
}
