export type UserRole = 'USER' | 'DRIVER' | 'ADMIN'
export type AccountType = 'user' | 'driver' | 'admin'

export type User = {
  id: number
  username: string
  email: string
  displayName: string
  role: UserRole
}

export type LoginCredentials = {
  identifier: string
  password: string
  accountType: AccountType
}

export type SignupData = {
  username: string
  email: string
  password: string
  displayName: string
  accountType: Exclude<AccountType, 'admin'>
}
