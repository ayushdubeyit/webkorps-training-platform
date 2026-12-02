import { Navigate, useLocation } from 'react-router-dom'
import type { ReactNode } from 'react'
import type { UserRole } from '../../types'
import { useAuth } from '../../features/auth/AuthProvider'

export function RequireAuth({ role, children }: { role: UserRole; children: ReactNode }) {
  const { user } = useAuth()
  const location = useLocation()
  if (!user) return <Navigate to="/login" replace state={{ from: location }} />
  if (user.role !== role) return <Navigate to={user.role === 'MANAGER' ? '/manager' : '/employee'} replace />
  return children
}
