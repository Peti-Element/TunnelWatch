import { useState, type FormEvent } from 'react'
import { Navigate, useNavigate } from 'react-router'
import { InvalidCredentialsError, login } from '../api/auth'
import { useAuth } from '../auth/authContext'
import StateMessage from '../components/StateMessage'

function LoginPage() {
  const { token, sessionExpired, signIn } = useAuth()
  const navigate = useNavigate()
  const [username, setUsername] = useState('')
  const [password, setPassword] = useState('')
  const [usernameError, setUsernameError] = useState(false)
  const [passwordError, setPasswordError] = useState(false)
  const [submitting, setSubmitting] = useState(false)
  const [error, setError] = useState<string | null>(null)

  if (token) {
    return <Navigate to="/machines" replace />
  }

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    if (submitting) {
      return
    }

    const emptyUsername = username.trim().length === 0
    const emptyPassword = password.trim().length === 0
    if (emptyUsername || emptyPassword) {
      setUsernameError(emptyUsername)
      setPasswordError(emptyPassword)
      setError(null)
      return
    }

    setSubmitting(true)
    setError(null)

    try {
      const jwt = await login(username.trim(), password)
      signIn(jwt)
      void navigate('/machines', { replace: true })
    } catch (err) {
      if (err instanceof InvalidCredentialsError) {
        setError('Pogrešno korisničko ime ili lozinka.')
      } else {
        setError('Poslužitelj nije dostupan. Pokušajte ponovno.')
      }
    } finally {
      setSubmitting(false)
    }
  }

  return (
    <div className="login-page">
      <div className="card login-card">
        <div className="login-header">
          <span className="brand-mark login-mark" aria-hidden="true">
            TW
          </span>
          <h1>Prijava</h1>
          <p className="subtitle">Prijavite se za pristup TunnelWatch nadzoru.</p>
        </div>

        {sessionExpired && error === null && (
          <StateMessage kind="warning">Sesija je istekla. Prijavite se ponovno.</StateMessage>
        )}

        <form className="login-form" onSubmit={handleSubmit} noValidate>
          <div className="form-field">
            <label htmlFor="username">Korisničko ime</label>
            <input
              id="username"
              type="text"
              autoComplete="username"
              placeholder="Unesite korisničko ime"
              value={username}
              disabled={submitting}
              aria-invalid={usernameError}
              onChange={(event) => {
                setUsername(event.target.value)
                setUsernameError(false)
                setError(null)
              }}
            />
            {usernameError && <span className="field-error">Obavezno polje.</span>}
          </div>

          <div className="form-field">
            <label htmlFor="password">Lozinka</label>
            <input
              id="password"
              type="password"
              autoComplete="current-password"
              value={password}
              disabled={submitting}
              aria-invalid={passwordError}
              onChange={(event) => {
                setPassword(event.target.value)
                setPasswordError(false)
                setError(null)
              }}
            />
            {passwordError && <span className="field-error">Obavezno polje.</span>}
          </div>

          <button type="submit" className="button button-primary login-submit" disabled={submitting}>
            {submitting ? 'Prijava u tijeku…' : 'Prijava'}
          </button>

          {error !== null && <StateMessage kind="error">{error}</StateMessage>}
        </form>
      </div>
    </div>
  )
}

export default LoginPage
