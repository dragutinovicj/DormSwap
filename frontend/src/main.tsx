import { useCallback, useEffect, useLayoutEffect, useRef, useState } from 'react'
import { createRoot } from 'react-dom/client'
import { ArrowLeftRight, Box, Building2, ChevronDown, ClipboardList, DoorOpen, Layers3, MapPin, MessagesSquare, Search, X } from 'lucide-react'
import '@fontsource-variable/manrope'
import '@fontsource-variable/space-grotesk'
import { DormModel } from './DormModel'
import { dormImage, dorms, type Dorm } from './dorms'
import { AuthScreen, ProfileScreen } from './Auth'
import { RoomScreen } from './RoomScreen'
import { ExchangeRequestsScreen } from './ExchangeRequestsScreen'
import { ExchangeOffersScreen } from './ExchangeOffersScreen'
import type { OfferChatTarget } from './OfferChat'
import { ChatWorkspace, type ChatWindow } from './ChatWorkspace'
import { subscribeToChat } from './chatApi'
import { ConversationsScreen } from './ConversationsScreen'
import { answerDemoOffer, createDemoExchange, type DemoExchange } from './demoExchange'
import type { OfferReply } from './offersApi'
import type { ExchangeRequest } from './exchangeRequestsApi'
import type { Room } from './roomApi'
import { currentStudent, isPreview, signOut, type StudentProfile } from './authApi'
import './style.css'

const steps = [
  { title: 'Unesi svoju sobu', description: 'Dodaj dom, broj sobe i podatke o smeštaju koji trenutno imaš.', icon: DoorOpen },
  { title: 'Izaberi šta tražiš', description: 'Pošalji zahtev za dom i tip sobe koji ti više odgovaraju.', icon: ClipboardList },
  { title: 'Dogovori razmenu', description: 'Pogledaj predloge, razgovaraj sa učesnicima i potvrdi razmenu.', icon: MessagesSquare },
]

function Brand() {
  return <a className="brand" href="#pocetna" aria-label="DormSwap, početna">
    <span className="brand-icon"><ArrowLeftRight size={20} strokeWidth={2.3} /></span>
    <span>Dorm<span className="brand-accent">Swap</span></span>
  </a>
}

function searchText(text: string) {
  return text.toLocaleLowerCase('sr-Latn').normalize('NFD')
    .replace(/\p{Diacritic}/gu, '').replaceAll('đ', 'dj').trim()
}

function DormInfo({ dorm }: { dorm: Dorm }) {
  return (
    <div className="dorm-info">
      <p>{dorm.description}</p>
      <dl>
        <div>
          <dt><MapPin size={15} aria-hidden="true" /> Adresa</dt>
          <dd>{dorm.address}</dd>
        </div>
        <div>
          <dt><Layers3 size={15} aria-hidden="true" /> Kategorija</dt>
          <dd>{dorm.category}</dd>
        </div>
      </dl>
    </div>
  )
}

function App() {
  const [content, setContent] = useState<Dorm | null>(null)
  const [page, setPage] = useState(() => window.location.hash.slice(1))
  const [profile, setProfile] = useState<StudentProfile | null>(null)
  const [chats, setChats] = useState<ChatWindow[]>([])
  const [chatConnectionRevision, setChatConnectionRevision] = useState(0)
  const chatFocus = useRef<string | HTMLButtonElement | null>(null)
  const [demoExchange, setDemoExchange] = useState<DemoExchange | null>(null)
  const chatTriggers = useRef(new Map<number, HTMLButtonElement>())
  const profileLink = useRef<HTMLAnchorElement>(null)
  const [checkingSession, setCheckingSession] = useState(!isPreview)
  const [sessionError, setSessionError] = useState('')
  const [registeredEmail, setRegisteredEmail] = useState('')
  const sessionCheck = useRef(0)
  const sessionChannel = useRef<BroadcastChannel | null>(null)
  const profileId = useRef<number | null>(null)
  const studentId = profile?.id
  const [selected, setSelected] = useState(dorms[0])
  const [query, setQuery] = useState('')
  const dialog = useRef<HTMLDialogElement>(null)
  const filteredDorms = dorms.filter((dorm) =>
    searchText(dorm.name + ' ' + dorm.address).includes(searchText(query)))

  useEffect(() => {
    if (content && !dialog.current?.open) dialog.current?.showModal()
    if (!content && dialog.current?.open) dialog.current.close()
  }, [content])

  useEffect(() => {
    const onHashChange = () => setPage(window.location.hash.slice(1))
    window.addEventListener('hashchange', onHashChange)
    return () => window.removeEventListener('hashchange', onHashChange)
  }, [])

  const authPage = page === 'prijava' || page === 'registracija'
  const roomPage = page === 'moja-soba'
  const requestsPage = page === 'moji-zahtevi'
  const offersPage = page === 'moje-ponude'
  const conversationsPage = page === 'razgovori'
  const protectedPage = page === 'profil' || roomPage || requestsPage || offersPage || conversationsPage

  useEffect(() => {
    if (authPage || protectedPage || page === 'pocetna') {
      window.scrollTo({ top: 0, behavior: 'instant' })
      return
    }
    const frame = requestAnimationFrame(() => document.getElementById(page)?.scrollIntoView())
    return () => cancelAnimationFrame(frame)
  }, [authPage, page, protectedPage])

  const applyProfile = useCallback((student: StudentProfile | null) => {
    const nextId = student?.id ?? null
    if (nextId !== profileId.current) {
      profileId.current = nextId
      setChats([])
      chatTriggers.current.clear()
      chatFocus.current = null
    }
    setProfile(student)
  }, [])

  useEffect(() => {
    if (isPreview) return
    let mounted = true
    const channel = typeof BroadcastChannel === 'function' ? new BroadcastChannel('dormswap-session') : null
    sessionChannel.current = channel

    async function synchronizeSession() {
      const check = ++sessionCheck.current
      try {
        const student = await currentStudent()
        if (!mounted || check !== sessionCheck.current) return
        applyProfile(student)
        setSessionError('')
      } catch {
        if (mounted && check === sessionCheck.current && profileId.current === null) {
          setSessionError('Prijava trenutno nije dostupna. Pokušaj ponovo za koji trenutak.')
        }
      } finally {
        if (mounted && check === sessionCheck.current) setCheckingSession(false)
      }
    }

    function synchronizeOnFocus() {
      void synchronizeSession()
    }

    channel?.addEventListener('message', synchronizeOnFocus)
    window.addEventListener('focus', synchronizeOnFocus)
    void synchronizeSession()

    return () => {
      mounted = false
      sessionChannel.current = null
      channel?.close()
      window.removeEventListener('focus', synchronizeOnFocus)
    }
  }, [applyProfile])

  useEffect(() => {
    if (protectedPage && !profile && !checkingSession && !sessionError) {
      window.location.replace('#prijava')
    }
  }, [checkingSession, profile, protectedPage, sessionError])

  useEffect(() => {
    if (isPreview || studentId === undefined) return
    return subscribeToChat(studentId, ({ chatId, ponudaId, clanovi, poruka }) => {
      if (profileId.current !== studentId) return
      const participantNames = Object.fromEntries(clanovi.map((clan) =>
        [clan.studentId, `${clan.ime} ${clan.prezime}`]))
      const other = clanovi.find((clan) => clan.studentId !== studentId)
      const title = clanovi.length === 2 && other
        ? `Razmena · ${participantNames[other.studentId]}`
        : `Grupna razmena · ${clanovi.length} učesnika`
      setChats((previous) => {
        const existing = previous.find((chat) => chat.offerId === ponudaId)
        const incoming = existing?.liveMessages ?? []
        if (incoming.some((message) => message.id === poruka.id)) return previous
        const opened: ChatWindow = {
          ...existing,
          offerId: ponudaId, chatId, title, participantNames,
          participantIds: clanovi.map((clan) => clan.studentId),
          liveMessages: [...incoming.slice(-49), poruka],
          minimized: false, unread: 0,
        }
        return [...previous.filter((chat) => chat.offerId !== ponudaId), opened]
      })
    }, () => setChatConnectionRevision((revision) => revision + 1))
  }, [studentId])

  function onSignedIn(student: StudentProfile) {
    sessionCheck.current += 1
    applyProfile(student)
    setCheckingSession(false)
    sessionChannel.current?.postMessage('changed')
    setDemoExchange(isPreview ? createDemoExchange(student.id) : null)
    setChats([])
    chatTriggers.current.clear()
    setSessionError('')
    setRegisteredEmail('')
    window.location.hash = 'profil'
  }

  async function onSignOut() {
    if (!isPreview) await signOut()
    sessionCheck.current += 1
    applyProfile(null)
    setCheckingSession(false)
    sessionChannel.current?.postMessage('changed')
    setDemoExchange(null)
    setChats([])
    chatTriggers.current.clear()
    setSessionError('')
    setRegisteredEmail('')
    window.location.hash = 'prijava'
  }

  useLayoutEffect(() => {
    const pending = chatFocus.current
    if (!pending) return
    chatFocus.current = null
    const element = typeof pending === 'string' ? document.getElementById(pending) : pending
    const fallback = document.getElementById('chat-workspace-launcher') ?? profileLink.current
    const target = element?.getClientRects().length ? element : fallback
    target?.focus({ preventScroll: true })
  }, [chats])

  function openChat(target: OfferChatTarget, trigger: HTMLButtonElement) {
    chatTriggers.current.set(target.offerId, trigger)
    chatFocus.current = `chat-dock-title-${target.offerId}`
    setChats((previous) => [
      ...previous.filter((chat) => chat.offerId !== target.offerId),
      { ...previous.find((chat) => chat.offerId === target.offerId), ...target, minimized: false, unread: 0 },
    ])
  }

  function showChat(offerId: number) {
    chatFocus.current = `chat-dock-title-${offerId}`
    setChats((previous) => {
      const selected = previous.find((chat) => chat.offerId === offerId)
      if (!selected) return previous
      return [
        ...previous.filter((chat) => chat.offerId !== offerId),
        { ...selected, minimized: false, unread: 0 },
      ]
    })
  }

  function minimizeChat(offerId: number) {
    chatFocus.current = `chat-shortcut-${offerId}`
    setChats((previous) => previous.map((chat) =>
      chat.offerId === offerId ? { ...chat, minimized: true } : chat))
  }

  function closeChat(offerId: number) {
    const opener = chatTriggers.current.get(offerId)
    chatTriggers.current.delete(offerId)
    chatFocus.current = chats.length === 1 && opener?.isConnected ? opener : 'chat-workspace-launcher'
    setChats((previous) => previous.filter((chat) => chat.offerId !== offerId))
  }

  const addUnread = useCallback((offerId: number, count: number) => {
    setChats((previous) => previous.map((chat) =>
      chat.offerId === offerId ? { ...chat, unread: chat.unread + count } : chat))
  }, [])

  const clearUnread = useCallback((offerId: number) => {
    setChats((previous) => {
      if (!previous.some((chat) => chat.offerId === offerId && chat.unread)) return previous
      return previous.map((chat) => chat.offerId === offerId ? { ...chat, unread: 0 } : chat)
    })
  }, [])

  function saveDemoRoom(room: Room) {
    setDemoExchange((current) => current && { ...current, room })
  }

  function saveDemoRequests(requests: ExchangeRequest[]) {
    setDemoExchange((current) => current && { ...current, requests })
  }

  function replyInDemo(offerId: number, reply: OfferReply) {
    if (!demoExchange || !profile) throw new Error('Probni profil nije otvoren.')
    const result = answerDemoOffer(demoExchange, offerId, profile.id, reply)
    setDemoExchange(result.next)
    return result.offer
  }

  function selectDorm(dorm: Dorm) {
    setSelected(dorm)
    setContent(null)
  }

  return (
    <>
      <header className={profile ? 'topbar topbar-signed' : 'topbar'} id="pocetna">
        <div className="shell header-inner">
          <Brand />
          <nav className="menu" aria-label="Glavna navigacija">
            <a href="#domovi">Domovi</a>
            <a href="#kako-radi">Kako radi</a>
            {profile && <a href="#moja-soba" aria-current={roomPage ? 'page' : undefined}>Moja soba</a>}
            {profile && <a href="#moji-zahtevi" aria-current={requestsPage ? 'page' : undefined}>Moji zahtevi</a>}
            {profile && <a href="#moje-ponude" aria-current={offersPage ? 'page' : undefined}>Moje ponude</a>}
            {profile && <a href="#razgovori" aria-current={conversationsPage ? 'page' : undefined}>Razgovori</a>}
          </nav>
          <a className="button button-outline login-button" ref={profileLink} href={profile ? '#profil' : '#prijava'}
            aria-label={profile ? `Moj profil, prijavljena osoba: ${profile.ime} ${profile.prezime}` : undefined}>
            {profile ? <><span>Moj profil</span><span className="login-name">{profile.ime}</span></> : 'Prijavi se'}
          </a>
        </div>
      </header>

      <main className="shell">
        {authPage ? (
          <AuthScreen key={page} mode={page === 'registracija' ? 'registracija' : 'prijava'}
            registeredEmail={registeredEmail}
            onRegistered={(email) => {
              setRegisteredEmail(email)
              window.location.hash = 'prijava'
            }}
            onSignedIn={onSignedIn} />
        ) : protectedPage ? (
          profile ? (roomPage ? <RoomScreen key={profile.id} studentId={profile.id} demoRoom={demoExchange?.room ?? null} onDemoRoomSave={saveDemoRoom} /> :
            requestsPage ? <ExchangeRequestsScreen key={profile.id} studentId={profile.id}
              demoRequests={demoExchange?.requests ?? []} demoHasRoom={Boolean(demoExchange?.room)}
              onDemoRequestsChange={saveDemoRequests} /> :
            offersPage ? <ExchangeOffersScreen key={profile.id} studentId={profile.id}
              studentName={`${profile.ime} ${profile.prezime}`} onOpenChat={openChat}
              demoOffers={demoExchange?.offers ?? []} onDemoReply={replyInDemo} /> :
            conversationsPage ? <ConversationsScreen key={profile.id} studentId={profile.id}
              demoOffers={demoExchange?.offers ?? []} chats={chats} onOpenChat={openChat} /> :
            <ProfileScreen key={profile.id} student={profile} onSignOut={onSignOut}
              demoExchange={demoExchange} openChatCount={chats.length} />) :
            <div className="profile-status" role="status">
              <p>{checkingSession ? 'Učitavanje profila…' : (sessionError || 'Prijavi se da otvoriš profil.')}</p>
              {!checkingSession && <a className="back-link" href="#prijava">Idi na prijavu</a>}
            </div>
        ) : <>
        <section className="hero" aria-labelledby="hero-heading">
          <div className="hero-copy">
            <div className="topic"><Building2 size={16} aria-hidden="true" /> Razmena soba u studentskim domovima</div>
            <h1 id="hero-heading">Pronađi sobu <span>koja ti odgovara.</span></h1>
            <p>Izaberi željeni dom, pronađi predlog razmene i dogovori se sa drugim studentima.</p>
            <div className="hero-actions">
              <a className="button button-primary" href="#domovi">Pogledaj domove</a>
              <a className="button button-outline" href="#kako-radi">Kako radi</a>
            </div>
          </div>

          <figure className="model" id="model" aria-label="Interaktivni prikaz studentskih domova">
            <DormModel key={selected.id} dorm={selected} />
            <figcaption className="model-caption">
              <div className="select-field">
                <label htmlFor="dorm-choice">Dom u prikazu</label>
                <div className="select-box">
                  <select id="dorm-choice" value={selected.id} onChange={(event) => {
                    const dorm = dorms.find((item) => item.id === event.target.value)
                    if (dorm) setSelected(dorm)
                  }}>
                    {dorms.map((dorm) => <option key={dorm.id} value={dorm.id}>{dorm.name}</option>)}
                  </select>
                  <ChevronDown size={18} aria-hidden="true" />
                </div>
              </div>
              <span className="model-hint">Skroluj ili prevuci model</span>
            </figcaption>
          </figure>
        </section>

        <section className="dorm-section" id="domovi" aria-labelledby="dorm-heading">
          <div className="section-heading">
            <h2 id="dorm-heading">Istraži domove</h2>
            <label className="dorm-search">
              <Search size={18} aria-hidden="true" />
              <input type="search" aria-label="Pretraži domove" placeholder="Pretraži domove" value={query}
                onChange={(event) => setQuery(event.target.value)} />
            </label>
          </div>

          {filteredDorms.length ? <div className="dorm-grid">
            {filteredDorms.map((dorm) => (
              <article className={dorm.id === selected.id ? 'dorm-card is-selected' : 'dorm-card'} key={dorm.id}>
                <button className="dorm-photo" onClick={() => setContent(dorm)}
                  aria-label={`Otvori fotografiju: ${dorm.name}`}>
                  <img src={dormImage(dorm)} alt={`Fotografija doma: ${dorm.name}`}
                    width="1920" height="470" loading="lazy" />
                </button>
                <div className="card-bottom">
                  <h3>{dorm.name}</h3>
                  <a href="#model" className="model-link" onClick={() => selectDorm(dorm)}
                    aria-label={`Prikaži 3D model: ${dorm.name}`}
                    aria-current={selected.id === dorm.id ? 'true' : undefined}>
                    <Box size={15} aria-hidden="true" /> 3D model
                  </a>
                </div>
                <DormInfo dorm={dorm} />
              </article>
            ))}
          </div> : <p className="empty-state" role="status">Nema domova koji odgovaraju pretrazi.</p>}
        </section>

        <section className="steps-section" id="kako-radi" aria-labelledby="steps-heading">
          <div className="section-heading">
            <h2 id="steps-heading">Kako radi razmena?</h2>
          </div>
          <div className="steps-grid">
            {steps.map(({ title, description, icon: Icon }) => (
              <article className="step" key={title}>
                <span className="step-icon"><Icon size={22} aria-hidden="true" /></span>
                <h3>{title}</h3>
                <p>{description}</p>
              </article>
            ))}
          </div>
        </section>
        </>}
      </main>

      <footer className="footer">
        <div className="shell footer-inner">
          <Brand />
          <a className="photo-credit" href="https://www.sc.rs/domovi">
            Podaci i fotografije · Studentski centar Beograd
            <img src="/dorms/studentski-centar.svg" width="45" height="29" alt="" />
          </a>
        </div>
      </footer>

      {profile && !authPage && chats.length > 0 && (
        <ChatWorkspace chats={chats} studentId={profile.id} studentName={`${profile.ime} ${profile.prezime}`}
          connectionRevision={chatConnectionRevision} onShow={showChat} onMinimize={minimizeChat}
          onClose={closeChat} onUnread={addUnread} onRead={clearUnread} />
      )}

      <dialog ref={dialog} aria-labelledby="dialog-title" onClose={() => setContent(null)}
        onClick={(event) => { if (event.target === event.currentTarget) setContent(null) }}>
        {content && <div className="dialog-body">
          <button className="dialog-close icon-button" onClick={() => setContent(null)} aria-label="Zatvori">
            <X size={20} />
          </button>
          <h2 id="dialog-title">{content.name}</h2>
          <img className="dialog-photo" src={dormImage(content)} alt={`Fotografija doma: ${content.name}`} />
          <DormInfo dorm={content} />
          <div className="dialog-actions">
            <a className="button button-primary" href="#model" onClick={() => selectDorm(content)}>Pogledaj 3D model</a>
            <a className="button button-outline" href={content.source}>Izvor podataka</a>
          </div>
        </div>}
      </dialog>
    </>
  )
}

const root = document.getElementById('root')
if (root) createRoot(root).render(<App />)
