import { createContext, useContext, useEffect, useMemo, useState, type ReactNode } from 'react'
import { authApi } from '../../services/platformApi'
import type { LoginResponse } from '../../services/apiTypes'
import type { UserRole } from '../../types'
import { isAccessTokenExpired } from '../../services/authToken'

const tokenKey = 'wtp.accessToken'
const userKey = 'wtp.user'
export interface AuthUser { userId: number; email: string; role: UserRole }
interface AuthContextValue {
  user: AuthUser | null
  login: (email: string, password: string) => Promise<LoginResponse>
  logout: () => void
}
const AuthContext = createContext<AuthContextValue | null>(null)

function readUser(): AuthUser | null {
  try {
    const token = localStorage.getItem(tokenKey)
    const stored = localStorage.getItem(userKey)
    if (!token || !stored) return null
    if (isAccessTokenExpired(token)) {
      localStorage.removeItem(tokenKey)
      localStorage.removeItem(userKey)
      return null
    }
    const user = JSON.parse(stored) as AuthUser
    return user.userId && user.email && ['MANAGER', 'EMPLOYEE'].includes(user.role) ? user : null
  } catch { return null }
}

export function AuthProvider({ children }: { children: ReactNode }) {
  const [user, setUser] = useState<AuthUser | null>(readUser)
  useEffect(() => {
    const onUnauthorized = () => setUser(null)
    const onStorage = (event: StorageEvent) => {
      if (event.key === tokenKey || event.key === userKey) setUser(readUser())
    }
    window.addEventListener('wtp:unauthorized', onUnauthorized)
    window.addEventListener('storage', onStorage)
    return () => {
      window.removeEventListener('wtp:unauthorized', onUnauthorized)
      window.removeEventListener('storage', onStorage)
    }
  }, [])
  const value = useMemo<AuthContextValue>(() => ({
    user,
    login: async (email, password) => {
      const response = await authApi.login(email, password)
      const nextUser = { userId: response.userId, email: response.email, role: response.role }
      localStorage.setItem(tokenKey, response.accessToken)
      localStorage.setItem(userKey, JSON.stringify(nextUser))
      setUser(nextUser)
      return response
    },
    logout: () => {
      localStorage.removeItem(tokenKey)
      localStorage.removeItem(userKey)
      setUser(null)
    },
  }), [user])
  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>
}

export function useAuth() {
  const value = useContext(AuthContext)
  if (!value) throw new Error('useAuth must be used within AuthProvider')
  return value
}
