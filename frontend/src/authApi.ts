export type StudentProfile = {
  id: number
  ime: string
  prezime: string
  brojIndeksa: string
  email: string
}

export type Registration = Pick<StudentProfile, 'ime' | 'prezime' | 'brojIndeksa' | 'email'> & {
  lozinka: string
}

export const isPreview = !import.meta.env.DEV
const spring = '/spring'

export function springPath(path: string) {
  return spring + path
}

export class AuthHttpError extends Error {
  constructor(readonly status: number, message: string) {
    super(message)
  }
}

export function isRedirect(response: Response) {
  return response.type === 'opaqueredirect' || (response.status >= 300 && response.status < 400)
}

export function checkApiResponse(response: Response, message: string) {
  if (isRedirect(response) || response.status === 401) {
    throw new AuthHttpError(response.status, 'Prijava je istekla. Prijavi se ponovo.')
  }
  if (response.status === 403) throw new AuthHttpError(403, 'Nemaš pristup ovoj radnji. Proveri koji je nalog prijavljen.')
  if (!response.ok) throw new AuthHttpError(response.status, message)
}

export async function springRequest(path: string, options: RequestInit = {}) {
  let response: Response
  try {
    response = await fetch(springPath(path), {
      credentials: 'same-origin',
      cache: 'no-store',
      redirect: 'manual',
      ...options,
    })
  } catch {
    throw new Error('Trenutno nema veze sa aplikacijom. Pokušaj ponovo za koji trenutak.')
  }
  return response
}

export async function csrfToken(path: '/login' | '/logout') {
  const response = await springRequest(path, { headers: { Accept: 'text/html' } })
  checkApiResponse(response, 'Trenutno ne možemo da pokrenemo ovu radnju. Pokušaj ponovo.')
  const page = new DOMParser().parseFromString(await response.text(), 'text/html')
  const token = page.querySelector<HTMLInputElement>('input[name="_csrf"]')?.value
  if (!token) throw new Error('Trenutno ne možemo da pokrenemo ovu radnju. Pokušaj ponovo.')
  return token
}

export async function currentStudent(): Promise<StudentProfile | null> {
  const response = await springRequest('/api/v1/studenti/me', {
    headers: { Accept: 'application/json' },
  })
  if (isRedirect(response) || response.status === 401 || response.status === 403) return null
  if (!response.ok) throw new AuthHttpError(response.status, 'Profil trenutno nije dostupan.')
  const profile: StudentProfile = await response.json()
  if (typeof profile.email !== 'string' || typeof profile.id !== 'number') {
    throw new Error('Odgovor sa profila nije u očekivanom formatu.')
  }
  return profile
}

export async function studentCsrfToken(studentId: number) {
  const token = await csrfToken('/logout')
  const activeStudent = await currentStudent()
  if (activeStudent?.id !== studentId) {
    throw new Error('Prijava se promenila. Osveži stranicu i proveri koji je nalog prijavljen.')
  }
  return token
}

export async function signIn(email: string, password: string) {
  const token = await csrfToken('/login')
  const response = await springRequest('/login', {
    method: 'POST',
    body: new URLSearchParams({ username: email.trim(), password, _csrf: token }),
  })
  if (response.status === 403) throw new Error('Prijava je istekla. Pokušaj ponovo.')
  if (!response.ok && !isRedirect(response)) {
    throw new AuthHttpError(response.status, 'Prijava nije uspela.')
  }
  const profile = await currentStudent()
  if (!profile || profile.email.trim().toLowerCase() !== email.trim().toLowerCase()) {
    throw new Error('Prijava na izabrani nalog nije uspela. Proveri email adresu i lozinku.')
  }
  return profile
}

export async function register(input: Registration) {
  const token = await csrfToken('/login')
  const response = await springRequest('/api/v1/auth/registracija', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json', Accept: 'application/json', 'X-CSRF-TOKEN': token },
    body: JSON.stringify(input),
  })
  if (response.status === 201) return
  if (response.status === 409) throw new Error('Za unete podatke već postoji nalog.')
  if (response.status === 400) throw new Error('Proveri email, broj indeksa i dužinu lozinke.')
  if (response.status === 403) throw new Error('Zahtev je istekao. Pokušaj ponovo.')
  throw new AuthHttpError(response.status, 'Nalog nije kreiran. Proveri podatke i pokušaj ponovo.')
}

export async function signOut() {
  const response = await springRequest('/logout', {
    method: 'POST',
    body: new URLSearchParams({ _csrf: await csrfToken('/logout') }),
  })
  if (!response.ok && !isRedirect(response)) {
    throw new AuthHttpError(response.status, 'Odjava nije uspela. Pokušaj ponovo.')
  }
}
