import { useCallback, useEffect, useLayoutEffect, useRef, useState, type FormEvent } from 'react'
import { MessageCircle, Minus, Send, X } from 'lucide-react'
import { isPreview } from './authApi'
import {
  loadChatMessages, maxMessageLength, openOfferChat, sendChatMessage,
  type ChatMessage, type ChatPage,
} from './chatApi'
import { offerTitle, participantName, type ExchangeOffer } from './offersApi'
import './offerChat.css'

const messageTime = new Intl.DateTimeFormat('sr-Latn', {
  day: 'numeric', month: 'short', hour: '2-digit', minute: '2-digit',
})
const demoPageSize = 3
const noLiveMessages: ChatMessage[] = []

export type OfferChatTarget = {
  offerId: number
  title: string
  participantIds: number[]
  participantNames: Record<number, string>
  chatId?: number
  liveMessages?: ChatMessage[]
}

export function offerChatTarget(offer: ExchangeOffer, studentId: number): OfferChatTarget {
  return {
    offerId: offer.id,
    title: offerTitle(offer, studentId),
    participantIds: [...new Set(offer.prelasci.map((transfer) => transfer.studentId))],
    participantNames: Object.fromEntries(offer.prelasci.map((transfer) =>
      [transfer.studentId, participantName(transfer)])),
  }
}

type ChatHistory = {
  messages: ChatMessage[]
  nextPage: number
  hasOlder: boolean
}

function mergeMessages(previous: ChatMessage[], incoming: ChatMessage[]) {
  const seen = new Set(previous.map((message) => message.id))
  const added = incoming.filter((message) => {
    if (seen.has(message.id)) return false
    seen.add(message.id)
    return true
  })
  if (!added.length) return previous
  return [...previous, ...added].sort((left, right) => {
    const elapsed = Date.parse(left.vremeSlanja) - Date.parse(right.vremeSlanja)
    return (Number.isFinite(elapsed) ? elapsed : left.vremeSlanja.localeCompare(right.vremeSlanja))
      || left.id - right.id
  })
}

const senderTones = ['mint', 'peach', 'lilac', 'gold', 'pink', 'sky', 'lime', 'violet', 'rose'] as const

export function chatParticipantName(position: number) {
  return position > 0 ? `Učesnik ${position}` : 'Učesnik'
}

function demoMessages(studentId: number, participantIds: number[]): ChatMessage[] {
  const [first, ...others] = participantIds.filter((id) => id !== studentId)
  const senders = first === undefined ? [studentId] : [first, studentId, ...others]
  const lines = [
    'Ćao, stigla mi je ponuda za razmenu.',
    'Zdravo! Možemo ovde da se dogovorimo.',
    'Sutra mogu da pokažem sobu.',
    'Da li vam odgovara da se nađemo u 16 h?',
    'Meni odgovara.',
    'Važi, vidimo se kod ulaza u dom.',
  ]
  const now = Date.now()
  return lines.map((tekst, index) => ({
    id: index + 1,
    posiljalacId: senders[index % senders.length],
    tekst,
    vremeSlanja: new Date(now - (lines.length - index) * 60000).toISOString(),
  })).reverse()
}

function ChatThread({ chatId, studentId, studentName, participantIds, participantNames, liveMessages,
  connectionRevision, minimized, onUnread }: {
  chatId: number
  studentId: number
  studentName: string
  participantIds: number[]
  participantNames: Record<number, string>
  liveMessages: ChatMessage[]
  connectionRevision: number
  minimized: boolean
  onUnread: (count: number) => void
}) {
  const [history, setHistory] = useState<ChatHistory>({ messages: liveMessages, nextPage: 0, hasOlder: false })
  const [demo] = useState(() => isPreview ? demoMessages(studentId, participantIds) : [])
  const [readMode, setReadMode] = useState<'latest' | 'older' | null>('latest')
  const [readError, setReadError] = useState('')
  const [sendError, setSendError] = useState('')
  const [draft, setDraft] = useState('')
  const [sending, setSending] = useState(false)
  const reading = useRef(false)
  const seenLatest = useRef<Set<number> | null>(null)
  const hidden = useRef(minimized)
  const otherIds = participantIds.filter((id) => id !== studentId)
  const followLatest = useRef(true)
  const viewport = useRef<HTMLDivElement>(null)
  const composer = useRef<HTMLTextAreaElement>(null)
  const scrollIntent = useRef<{ mode: 'bottom' | 'preserve'; height: number; top: number } | null>(null)

  const readPage = useCallback(async (page: number): Promise<ChatPage> => {
    if (!isPreview) return loadChatMessages(chatId, page)
    const start = page * demoPageSize
    return {
      poruke: demo.slice(start, start + demoPageSize),
      imaStarijih: start + demoPageSize < demo.length,
    }
  }, [chatId, demo])

  useLayoutEffect(() => {
    hidden.current = minimized
    const box = viewport.current
    if (!minimized && box && followLatest.current) box.scrollTop = box.scrollHeight
  }, [minimized])

  const readLatest = useCallback(async () => {
    if (reading.current) return
    reading.current = true
    setReadMode('latest')
    try {
      const page = await readPage(0)
      const seen = seenLatest.current
      if (seen && hidden.current) {
        const newMessages = page.poruke.filter((message) =>
          message.posiljalacId !== studentId && !seen.has(message.id))
        if (newMessages.length) onUnread(newMessages.length)
      }
      seenLatest.current ??= new Set()
      page.poruke.forEach((message) => seenLatest.current?.add(message.id))
      if (!hidden.current && followLatest.current && page.poruke.length) {
        scrollIntent.current = { mode: 'bottom', height: 0, top: 0 }
      }
      setHistory((previous) => {
        const seen = new Set(previous.messages.map((message) => message.id))
        const gap = page.imaStarijih && page.poruke.length > 0
          && !page.poruke.some((message) => seen.has(message.id))
        const nextPage = previous.nextPage === 0 || gap ? 1 : previous.nextPage
        return {
          messages: mergeMessages(previous.messages, page.poruke),
          nextPage,
          hasOlder: nextPage === 1 ? page.imaStarijih : previous.hasOlder,
        }
      })
      setReadError('')
    } catch (failure) {
      setReadError(failure instanceof Error ? failure.message : 'Nove poruke se trenutno ne učitavaju.')
    } finally {
      reading.current = false
      setReadMode(null)
    }
  }, [onUnread, readPage, studentId])

  useEffect(() => {
    void readLatest()
  }, [readLatest, connectionRevision])

  useLayoutEffect(() => {
    if (!liveMessages.length) return
    seenLatest.current ??= new Set()
    liveMessages.forEach((message) => seenLatest.current?.add(message.id))
    if (!hidden.current && followLatest.current) {
      scrollIntent.current = { mode: 'bottom', height: 0, top: 0 }
    }
    setHistory((previous) => {
      const merged = mergeMessages(previous.messages, liveMessages)
      return merged === previous.messages ? previous : { ...previous, messages: merged }
    })
  }, [liveMessages])

  useLayoutEffect(() => {
    const intent = scrollIntent.current
    const box = viewport.current
    if (!box || !intent) return
    box.scrollTop = intent.mode === 'bottom' ? box.scrollHeight : box.scrollHeight - intent.height + intent.top
    scrollIntent.current = null
  }, [history.messages])

  async function readOlder() {
    if (reading.current || !history.hasOlder) return
    reading.current = true
    setReadError('')
    setReadMode('older')
    try {
      const page = await readPage(history.nextPage)
      const box = viewport.current
      if (box) scrollIntent.current = { mode: 'preserve', height: box.scrollHeight, top: box.scrollTop }
      setHistory((previous) => ({
        messages: mergeMessages(previous.messages, page.poruke),
        nextPage: previous.nextPage + 1,
        hasOlder: page.imaStarijih,
      }))
    } catch (failure) {
      setReadError(failure instanceof Error ? failure.message : 'Starije poruke trenutno nisu dostupne.')
    } finally {
      reading.current = false
      setReadMode(null)
    }
  }

  async function send(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    const text = draft.trim()
    if (sending || !text || text.length > maxMessageLength) return
    setSendError('')
    setSending(true)
    try {
      const message: ChatMessage = isPreview ? {
        id: Date.now(), posiljalacId: studentId, tekst: text, vremeSlanja: new Date().toISOString(),
      } : await sendChatMessage(chatId, text, studentId)
      scrollIntent.current = { mode: 'bottom', height: 0, top: 0 }
      setHistory((previous) => ({ ...previous, messages: mergeMessages(previous.messages, [message]) }))
      setDraft('')
      followLatest.current = true
      if (!hidden.current) composer.current?.focus()
    } catch (failure) {
      setSendError(failure instanceof Error ? failure.message : 'Poruka nije poslata.')
    } finally {
      setSending(false)
    }
  }

  return (
    <>
      {history.hasOlder && (
        <div className="chat-history-actions">
          <button className="button button-outline chat-small-button" type="button"
            disabled={readMode !== null} onClick={readOlder}>
            {readMode === 'older' ? 'Učitavanje…' : 'Učitaj starije poruke'}
          </button>
        </div>
      )}
      {readError && <p className="form-message error" role="status">{readError}</p>}
      <div className="chat-viewport" ref={viewport} role="log" aria-label="Poruke grupnog četa" tabIndex={0}
        onScroll={(event) => {
          if (hidden.current) return
          const box = event.currentTarget
          followLatest.current = box.scrollHeight - box.clientHeight - box.scrollTop < 48
        }}>
        {history.messages.length === 0 ? (
          <p className="chat-empty room-muted">
            {readMode === 'latest' ? 'Učitavanje poruka…' : readError ? 'Poruke nisu učitane.' : 'Još nema poruka.'}
          </p>
        ) : (
          <ol className="chat-messages">
            {history.messages.map((message) => {
              const own = message.posiljalacId === studentId
              const time = new Date(message.vremeSlanja)
              const suppliedName = [message.posiljalacIme, message.posiljalacPrezime]
                .filter((part) => typeof part === 'string').join(' ').trim()
              const name = own ? studentName : suppliedName || participantNames[message.posiljalacId]
                || chatParticipantName(participantIds.indexOf(message.posiljalacId) + 1)
              const avatar = name.split(/\s+/).slice(0, 2).map((word) => word[0]).join('').toUpperCase()
              const slot = otherIds.indexOf(message.posiljalacId)
              const tone = own ? 'own' : senderTones[(slot < 0 ? message.posiljalacId : slot) % senderTones.length]
              return (
                <li className={own ? 'chat-message own' : 'chat-message'} data-sender-tone={tone} key={message.id}>
                  <div className="chat-message-meta">
                    <span className="chat-sender-avatar" aria-hidden="true">{avatar}</span>
                    <strong>{name}{own && ' (ti)'}</strong>
                    {!Number.isNaN(time.getTime()) && (
                      <time dateTime={message.vremeSlanja}>{messageTime.format(time)}</time>
                    )}
                  </div>
                  <p>{message.tekst}</p>
                </li>
              )
            })}
          </ol>
        )}
      </div>
      <form className="room-form chat-composer" onSubmit={send}>
        {sendError && <p className="form-message error" role="alert">{sendError}</p>}
        <label>
          Poruka
          <textarea ref={composer} value={draft} onChange={(event) => setDraft(event.target.value)}
            readOnly={sending} rows={2} maxLength={maxMessageLength} placeholder="Napiši poruku…" required />
        </label>
        <div className="chat-compose-actions">
          <button className="button button-primary" type="submit" disabled={sending || !draft.trim()}>
            <Send size={15} aria-hidden="true" /> {sending ? 'Slanje…' : 'Pošalji poruku'}
          </button>
        </div>
      </form>
    </>
  )
}

export function OfferChatDock({ target, studentId, studentName, connectionRevision, expanded,
  onMinimize, onClose, onUnread, onRead }: {
  target: OfferChatTarget
  studentId: number
  studentName: string
  connectionRevision: number
  expanded: boolean
  onMinimize: (offerId: number) => void
  onClose: (offerId: number) => void
  onUnread: (offerId: number, count: number) => void
  onRead: (offerId: number) => void
}) {
  const { offerId, title, participantIds, participantNames, chatId: incomingChatId, liveMessages } = target
  const [openedChatId, setOpenedChatId] = useState<number | null>(() => isPreview ? offerId : null)
  const chatId = incomingChatId ?? openedChatId
  const [opening, setOpening] = useState(!isPreview)
  const [error, setError] = useState('')
  const [revision, setRevision] = useState(0)
  const titleId = `chat-dock-title-${offerId}`
  const offerLabelId = `chat-dock-offer-${offerId}`

  useEffect(() => {
    if (isPreview || incomingChatId !== undefined) return
    let active = true
    openOfferChat(offerId, studentId)
      .then((id) => { if (active) setOpenedChatId(id) })
      .catch((failure) => {
        if (active) setError(failure instanceof Error ? failure.message : 'Grupni čet nije otvoren.')
      })
      .finally(() => { if (active) setOpening(false) })
    return () => { active = false }
  }, [revision, offerId, studentId, incomingChatId])

  useEffect(() => {
    if (expanded) onRead(offerId)
  }, [expanded, offerId, onRead])

  const recordUnread = useCallback((count: number) => {
    onUnread(offerId, count)
  }, [offerId, onUnread])

  return (
    <div className="chat-dock" role="dialog" aria-labelledby={`${titleId} ${offerLabelId}`} hidden={!expanded}
      onKeyDown={(event) => {
        if (event.key === 'Escape') {
          event.stopPropagation()
          onMinimize(offerId)
        }
      }}>
      <div className="chat-dock-header">
        <span className="chat-dock-icon" aria-hidden="true"><MessageCircle size={20} /></span>
        <div className="chat-dock-heading">
          <h2 id={titleId} tabIndex={-1}>Grupni čet</h2>
          <p id={offerLabelId}>{title} · #{offerId}</p>
        </div>
        <button type="button" className="chat-dock-control"
          aria-label={`Umanji čet za ponudu ${offerId}`} onClick={() => onMinimize(offerId)}>
          <Minus size={17} aria-hidden="true" />
        </button>
        <button type="button" className="chat-dock-control"
          aria-label={`Zatvori čet za ponudu ${offerId}`} onClick={() => onClose(offerId)}>
          <X size={17} aria-hidden="true" />
        </button>
      </div>
      <div className="chat-dock-body">
        {chatId === null && opening && <p className="room-muted" role="status">Otvaranje četa…</p>}
        {chatId === null && error && (
          <div>
            <p className="form-message error" role="alert">{error}</p>
            <button className="button button-outline" type="button" onClick={() => {
              setError('')
              setOpening(true)
              setRevision((value) => value + 1)
            }}>Pokušaj ponovo</button>
          </div>
        )}
        {chatId !== null && <ChatThread key={chatId} chatId={chatId} studentId={studentId} studentName={studentName}
          participantIds={participantIds} participantNames={participantNames} liveMessages={liveMessages ?? noLiveMessages}
          connectionRevision={connectionRevision} minimized={!expanded} onUnread={recordUnread} />}
      </div>
    </div>
  )
}
