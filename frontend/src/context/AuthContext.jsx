import { createContext, useCallback, useContext, useEffect, useMemo, useState } from 'react'
import { authApi } from '../services/endpoints'
import { tokenStore as store } from '../services/api'

const AuthContext = createContext(null)

export function AuthProvider({ children }) {
  const [user, setUser] = useState(() => (store.get() ? store.getUser() : null))

  /** Saves the JWT + basic profile that the backend returned after a verified code. */
  const startSession = useCallback((data) => {
    const u = { username: data.username, fullName: data.fullName, role: data.role }
    store.set(data.token)
    store.setUser(u)
    setUser(u)
    return u
  }, [])

  const requestOtp = useCallback((email) => authApi.requestOtp({ email: email.trim() }), [])

  const verifyOtp = useCallback(async (email, code) => {
    const { data } = await authApi.verifyOtp({ email: email.trim(), code: code.trim() })
    return startSession(data)
  }, [startSession])

  const logout = useCallback(() => {
    store.clear()
    setUser(null)
  }, [])

  // Refresh the profile once on load (also validates the stored token; a 401 logs out).
  useEffect(() => {
    if (!store.get()) return
    authApi.me().then(({ data }) => {
      const u = { username: data.username, fullName: data.fullName, role: data.role }
      store.setUser(u)
      setUser(u)
    }).catch(() => { /* 401 handled by the axios interceptor */ })
  }, [])

  const value = useMemo(() => ({
    user, isOwner: user?.role === 'OWNER', isMember: user?.role === 'MEMBER',
    requestOtp, verifyOtp, startSession, logout,
  }), [user, requestOtp, verifyOtp, startSession, logout])
  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>
}

export const useAuth = () => useContext(AuthContext)
