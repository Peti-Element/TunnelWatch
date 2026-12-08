import { useCallback, useMemo, useState, type ReactNode } from 'react'
import { AuthContext } from './authContext'
import { clearToken, getToken, saveToken } from './tokenStorage'

export function AuthProvider({ children }: { children: ReactNode }) {
  const [token, setToken] = useState<string | null>(() => getToken())
  const [sessionExpired, setSessionExpired] = useState(false)

  const signIn = useCallback((newToken: string) => {
    saveToken(newToken)
    setToken(newToken)
    setSessionExpired(false)
  }, [])

  const signOut = useCallback(() => {
    clearToken()
    setToken(null)
    setSessionExpired(false)
  }, [])

  const expireSession = useCallback(() => {
    clearToken()
    setToken(null)
    setSessionExpired(true)
  }, [])

  const value = useMemo(
    () => ({ token, sessionExpired, signIn, signOut, expireSession }),
    [token, sessionExpired, signIn, signOut, expireSession],
  )

  return <AuthContext value={value}>{children}</AuthContext>
}
