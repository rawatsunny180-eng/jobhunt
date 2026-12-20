import { createContext, useCallback, useContext, useEffect, useState } from 'react'
import { api, clearToken, getToken, setToken, setUnauthorizedHandler } from './api'

const AuthContext = createContext(null)

export function AuthProvider({ children }) {
  const [user, setUser] = useState(null)
  const [loading, setLoading] = useState(!!getToken())
  const [error, setError] = useState('') // e.g. DevProfile isn't running

  const signOut = useCallback(() => {
    clearToken()
    setUser(null)
  }, [])

  // DevProfile checks the Google login and returns our token and user in one answer.
  const signIn = useCallback(async (idToken) => {
    const res = await api('/auth/google', { method: 'POST', body: { idToken } })
    setToken(res.token)
    setError('')
    setUser(res.user)
  }, [])

  // Uses a saved token. Only a 401 signs out; if DevProfile is just switched off, the token is kept.
  const restore = useCallback(() => {
    if (!getToken()) return
    setLoading(true)
    setError('')
    api('/me').then(setUser)
      .catch((e) => { if (e.status !== 401) setError(e.message) })
      .finally(() => setLoading(false))
  }, [])

  useEffect(() => {
    setUnauthorizedHandler(() => setUser(null))
    restore()
  }, [restore])

  return <AuthContext.Provider value={{ user, loading, error, signIn, signOut, restore }}>{children}</AuthContext.Provider>
}

export const useAuth = () => useContext(AuthContext)
