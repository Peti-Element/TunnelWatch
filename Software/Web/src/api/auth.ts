import { BackendUnavailableError } from './gateways'

export class InvalidCredentialsError extends Error {}

type LoginResponse = {
  token?: string
}

export async function login(username: string, password: string): Promise<string> {
  let response: Response
  try {
    response = await fetch('/api/auth/login', {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
        Accept: 'application/json',
      },
      body: JSON.stringify({ username, password }),
    })
  } catch {
    throw new BackendUnavailableError('Poslužitelj nije dostupan.')
  }

  if (response.status === 401) {
    throw new InvalidCredentialsError('Pogrešno korisničko ime ili lozinka.')
  }
  if (!response.ok) {
    throw new BackendUnavailableError(`Backend je vratio grešku ${response.status}.`)
  }

  const data = (await response.json()) as LoginResponse
  if (!data.token) {
    throw new BackendUnavailableError('Backend nije vratio token.')
  }

  return data.token
}
