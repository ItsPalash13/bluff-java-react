import { apiBaseUrl } from '../config'

export class ApiError extends Error {
  constructor(message, status) {
    super(message)
    this.name = 'ApiError'
    this.status = status
  }
}

async function readBody(response) {
  const text = await response.text()
  if (!text) {
    return null
  }
  try {
    return JSON.parse(text)
  } catch {
    return null
  }
}

export async function api(path, options = {}) {
  const response = await fetch(`${apiBaseUrl}${path}`, {
    ...options,
    credentials: 'include',
  })
  const body = await readBody(response)
  if (!response.ok) {
    throw new ApiError(body?.message || 'Something went wrong', response.status)
  }
  return body
}
