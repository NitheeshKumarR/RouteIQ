import type { LoginCredentials, SignupData, User } from '../types/user'
import { apiFetch, apiUrl, clearAuthUser, readApiError, saveAuthUser } from './apiClient'

export async function login(credentials: LoginCredentials): Promise<User> {
  const role = credentials.accountType.toUpperCase()
  const response = await fetch(apiUrl('/api/auth/login'), {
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
    throw new Error(await readApiError(response))
  }
  const user = (await response.json()) as User
  saveAuthUser(user)
  return user
}

export async function signup(data: SignupData): Promise<User> {
  const endpoint = data.accountType === 'driver' ? '/api/auth/signup/driver' : '/api/auth/signup/customer'
  const response = await fetch(apiUrl(endpoint), {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    credentials: 'include',
    body: JSON.stringify({
      username: data.username.trim(),
      email: data.email.trim(),
      displayName: data.displayName.trim(),
      password: data.password,
      role: data.accountType === 'driver' ? 'DRIVER' : 'USER',
      licenseNumber: data.licenseNumber?.trim() || undefined,
      licenseExpiryDate: data.licenseExpiryDate || undefined,
      phoneNumber: data.phoneNumber?.trim() || undefined,
      address: data.address?.trim() || undefined,
      emergencyContact: data.emergencyContact?.trim() || undefined,
    }),
  })
  if (!response.ok) {
    throw new Error(await readApiError(response))
  }
  return (await response.json()) as User
}

export async function logout(): Promise<void> {
  try {
    await apiFetch('/api/auth/logout', { method: 'POST' })
  } catch {
    // ignore logout network errors
  } finally {
    clearAuthUser()
  }
}

export async function fetchCurrentUser(): Promise<User> {
  return apiFetch<User>('/api/users/me')
}

export async function getGoogleOAuthUrl(redirectUri: string): Promise<{ configured: boolean; authUrl?: string; message?: string }> {
  return apiFetch(`/api/auth/oauth2/google/url?redirectUri=${encodeURIComponent(redirectUri)}`)
}

export async function exchangeGoogleCode(code: string, redirectUri: string): Promise<User> {
  const user = await apiFetch<User>('/api/auth/oauth2/google', {
    method: 'POST',
    body: JSON.stringify({ code, redirectUri }),
  })
  saveAuthUser(user)
  return user
}

export async function forgotPassword(email: string): Promise<{ message: string }> {
  return apiFetch('/api/auth/forgot-password', {
    method: 'POST',
    body: JSON.stringify({ email }),
  })
}

export async function resetPassword(token: string, newPassword: string): Promise<{ message: string }> {
  return apiFetch('/api/auth/reset-password', {
    method: 'POST',
    body: JSON.stringify({ token, newPassword }),
  })
}
