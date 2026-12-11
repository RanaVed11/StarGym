export const homePath = (role) => (role === 'OWNER' ? '/dashboard/owner' : role === 'MEMBER' ? '/member' : '/dashboard/staff')
