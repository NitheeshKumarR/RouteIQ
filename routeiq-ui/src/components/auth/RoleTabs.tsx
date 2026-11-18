import type { AccountType } from '../../types/user'

type RoleTabsProps = {
  activeRole: AccountType
  onChange: (role: AccountType) => void
  hideAdmin?: boolean
}

const roles: Array<{ value: AccountType; label: string }> = [
  { value: 'admin', label: 'Admin' },
  { value: 'driver', label: 'Driver' },
  { value: 'user', label: 'User' },
]

export function RoleTabs({ activeRole, onChange, hideAdmin = false }: RoleTabsProps) {
  const visibleRoles = hideAdmin ? roles.filter((role) => role.value !== 'admin') : roles

  return (
    <div className={`role-tabs ${hideAdmin ? 'role-tabs-signup' : ''}`} role="tablist" aria-label="Account type">
      {visibleRoles.map((role) => (
        <button
          key={role.value}
          className={activeRole === role.value ? 'role-tab active' : 'role-tab'}
          type="button"
          role="tab"
          aria-selected={activeRole === role.value}
          onClick={() => onChange(role.value)}
        >
          <span className={`role-tab-icon role-tab-icon-${role.value}`} aria-hidden="true"></span>
          <span>{role.label}</span>
        </button>
      ))}
    </div>
  )
}
