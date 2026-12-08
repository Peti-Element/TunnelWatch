import { createContext, useContext } from 'react'

export type AuthContextValue = {
  token: string | null
  sessionExpired: boolean
  signIn: (token: string) => void
  signOut: () => void
  expireSession: () => void
}

export const AuthContext = createContext<AuthContextValue | null>(null)

export function useAuth(): AuthContextValue {
  const context = useContext(AuthContext)
  if (context === null) {
    throw new Error('useAuth mora biti pozvan unutar AuthProvidera.')
  }
  return context
}
