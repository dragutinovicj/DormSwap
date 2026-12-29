import { useState, type FormEvent } from 'react'
import { ArrowLeft, Eye, EyeOff, LogOut } from 'lucide-react'
import { isPreview, register, signIn, type StudentProfile } from './authApi'
import { ProfileOverview } from './ProfileOverview'
import type { DemoExchange } from './demoExchange'
import './auth.css'

export type AuthMode = 'prijava' | 'registracija'

export const previewStudent: StudentProfile = {
  id: 1,
  ime: 'Ana',
  prezime: 'Petrović',
  brojIndeksa: '301/2026',
  email: 'ana.petrovic@example.com',
}

type AuthScreenProps = {
  mode: AuthMode
  registeredEmail: string
  onRegistered: (email: string) => void
  onSignedIn: (profile: StudentProfile) => void
}

export function AuthScreen({ mode, registeredEmail, onRegistered, onSignedIn }: AuthScreenProps) {
  const [showPassword, setShowPassword] = useState(false)
  const [pending, setPending] = useState(false)
  const [error, setError] = useState('')
  const creating = mode === 'registracija'

  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    if (pending || isPreview) return
    const data = new FormData(event.currentTarget)
    const read = (name: string) => String(data.get(name) ?? '')
    const email = read('email').trim()
    const lozinka = read('lozinka')
    if (creating && new TextEncoder().encode(lozinka).length > 72) {
      setError('Izaberi lozinku kraću od 72 bajta.')
      return
    }
    setError('')
    setPending(true)
    try {
      if (creating) {
        await register({
          ime: read('ime').trim(),
          prezime: read('prezime').trim(),
          brojIndeksa: read('brojIndeksa').trim(),
          email,
          lozinka,
        })
        onRegistered(email)
      } else {
        onSignedIn(await signIn(email, lozinka))
      }
    } catch (failure) {
      setError(failure instanceof Error ? failure.message : 'Zahtev nije uspeo. Pokušaj ponovo.')
    } finally {
      setPending(false)
    }
  }

  return (
    <section className="auth-layout" aria-labelledby="auth-title">
      <div className="auth-panel">
        <a className="back-link" href="#pocetna"><ArrowLeft size={17} aria-hidden="true" /> Početna</a>
        <div className="auth-tabs" aria-label="Prijava i registracija">
          <a href="#prijava" aria-current={creating ? undefined : 'page'}>Prijava</a>
          <a href="#registracija" aria-current={creating ? 'page' : undefined}>Registracija</a>
        </div>

        <div className="auth-copy">
          <h1 id="auth-title">{creating ? 'Napravi nalog' : 'Prijavi se'}</h1>
          <p>{creating ? 'Unesi podatke sa kojima želiš da koristiš DormSwap.' : 'Pristupi svom profilu i zahtevima za razmenu sobe.'}</p>
        </div>

        {!creating && registeredEmail && <p className="form-message success" role="status">Nalog je kreiran. Sada možeš da se prijaviš.</p>}
        {isPreview && (
          <p className="form-message preview" role="status">
            Ovo je pregled. Probni profil otvaraš bez unosa podataka.
          </p>
        )}
        {error && <p className="form-message error" role="alert">{error}</p>}

        <form className="auth-form" onSubmit={submit} aria-busy={pending}>
          <fieldset disabled={pending || isPreview}>
            {creating && <>
              <div className="field-pair">
                <label>Ime<input name="ime" autoComplete="given-name" required maxLength={50} placeholder="Ana" /></label>
                <label>Prezime<input name="prezime" autoComplete="family-name" required maxLength={50} placeholder="Petrović" /></label>
              </div>
              <label>Broj indeksa
                <input name="brojIndeksa" autoComplete="off" required maxLength={30} placeholder="301/2026" />
              </label>
            </>}
            <label>Email adresa
              <input name="email" type="email" autoComplete={creating ? 'email' : 'username'} required maxLength={254}
                defaultValue={creating || isPreview ? '' : registeredEmail} placeholder="ime@primer.rs" />
            </label>
            <label htmlFor="dormswap-password">Lozinka</label>
            <div className="password-wrap">
              <input name="lozinka" autoComplete={creating ? 'new-password' : 'current-password'} required
                minLength={creating ? 12 : undefined} maxLength={creating ? 72 : undefined}
                id="dormswap-password" type={showPassword ? 'text' : 'password'}
                aria-describedby={creating ? 'password-hint' : undefined} placeholder="Unesi lozinku" />
              <button className="password-toggle icon-button" type="button"
                onClick={() => setShowPassword(!showPassword)}
                aria-label={showPassword ? 'Sakrij lozinku' : 'Prikaži lozinku'}>
                {showPassword ? <EyeOff size={18} /> : <Eye size={18} />}
              </button>
            </div>
            {creating && <span id="password-hint" className="field-hint">Najmanje 12 znakova.</span>}
            {!isPreview && <button type="submit" className="button button-primary auth-submit">
              {pending ? (creating ? 'Kreiranje naloga…' : 'Prijavljivanje…') : (creating ? 'Kreiraj nalog' : 'Prijavi se')}
            </button>}
          </fieldset>
          {isPreview && <button type="button" className="button button-primary demo-action"
            onClick={() => onSignedIn(previewStudent)}>Otvori probni profil</button>}
        </form>

        <p className="switch-auth">
          {creating ? 'Već imaš nalog?' : 'Još nemaš nalog?'}{' '}
          <a href={creating ? '#prijava' : '#registracija'}>{creating ? 'Prijavi se' : 'Registruj se'}</a>
        </p>
      </div>
    </section>
  )
}

export function ProfileScreen({ student, onSignOut, demoExchange, openChatCount }: {
  student: StudentProfile
  onSignOut: () => Promise<void>
  demoExchange: DemoExchange | null
  openChatCount: number
}) {
  const [pending, setPending] = useState(false)
  const [error, setError] = useState('')

  async function logout() {
    if (pending) return
    setPending(true)
    setError('')
    try {
      await onSignOut()
    } catch (failure) {
      setError(failure instanceof Error ? failure.message : 'Odjava nije uspela.')
    } finally {
      setPending(false)
    }
  }

  return (
    <section className="profile-screen" aria-labelledby="profile-title">
      <div className="profile-top">
        <div>
          <p>{isPreview ? 'Probni profil' : 'Moj profil'}</p>
          <h1 id="profile-title">Zdravo, {student.ime}.</h1>
        </div>
        <button type="button" className="button button-outline" disabled={pending} onClick={logout}>
          <LogOut size={16} aria-hidden="true" /> {pending ? 'Odjavljivanje…' : 'Odjavi se'}
        </button>
      </div>
      {error && <p className="form-message error" role="alert">{error}</p>}
      <ProfileOverview demoExchange={demoExchange} openChatCount={openChatCount} />
      <div className="profile-card">
        <h2>Podaci o nalogu</h2>
        <dl>
          <div><dt>Ime i prezime</dt><dd>{student.ime} {student.prezime}</dd></div>
          <div><dt>Broj indeksa</dt><dd>{student.brojIndeksa}</dd></div>
          <div><dt>Email adresa</dt><dd>{student.email}</dd></div>
        </dl>
      </div>
    </section>
  )
}
