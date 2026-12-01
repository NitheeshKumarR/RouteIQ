export type UserRole = 'CUSTOMER' | 'USER' | 'DRIVER' | 'ADMIN'
export type AccountType = 'user' | 'driver' | 'admin'

export type User = {
  id: number
  username: string
  email: string
  displayName: string
  role: UserRole
  accountStatus?: string
  phoneNumber?: string
  address?: string
  driverApprovalStatus?: 'PENDING' | 'APPROVED' | 'REJECTED' | 'SUSPENDED' | null
  driverRejectionReason?: string | null
  createdAt?: string
  token?: string | null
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
  licenseNumber?: string
  licenseExpiryDate?: string
  phoneNumber?: string
  address?: string
  emergencyContact?: string
}
