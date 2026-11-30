import type { LoginCredentials, SignupData, User } from '../types/user'

async function readError(response: Response): Promise<string> {
  try {
    const body = await response.json() as { message?: string }
    return body.message || 'The request could not be completed.'
  } catch {
    return 'The request could not be completed.'
  }
}

export async function login(credentials: LoginCredentials): Promise<User> {
  const role = credentials.accountType.toUpperCase()
  const response = await fetch('/api/auth/login', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    credentials: 'include',
    body: JSON.stringify({
      identifier: credentials.identifier.trim(),
      password: credentials.password,
      role,
    }),
  })
  if (!response.ok) {
    throw new Error(await readError(response))
  }
  return await response.json() as User
}

export async function signup(data: SignupData): Promise<User> {
  const response = await fetch('/api/auth/signup', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    credentials: 'include',
    body: JSON.stringify({
      username: data.username.trim(),
      email: data.email.trim(),
      displayName: data.displayName.trim(),
      password: data.password,
      role: data.accountType.toUpperCase(),
    }),
  })
  if (!response.ok) {
    throw new Error(await readError(response))
  }
  return await response.json() as User
}

export async function logout(): Promise<void> {
  await fetch('/api/auth/logout', {
    method: 'POST',
    credentials: 'include',
  })
}
