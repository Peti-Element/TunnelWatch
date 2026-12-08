const TOKEN_KEY = 'tunnelwatch_token'

let memoryToken: string | null = null

export function getToken(): string | null {
  try {
    return window.sessionStorage.getItem(TOKEN_KEY) ?? memoryToken
  } catch {
    return memoryToken
  }
}

export function saveToken(token: string): void {
  memoryToken = token
  try {
    window.sessionStorage.setItem(TOKEN_KEY, token)
  } catch {
    // Ako sessionStorage nije dostupan, token ostaje u memoriji.
  }
}

export function clearToken(): void {
  memoryToken = null
  try {
    window.sessionStorage.removeItem(TOKEN_KEY)
  } catch {
    // Ignoriraj grešku pristupa pohrani pri odjavi.
  }
}
