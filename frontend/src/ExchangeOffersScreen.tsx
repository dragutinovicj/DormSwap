import { useEffect, useRef, useState, type FormEvent } from 'react'
import { ArrowLeft, ArrowLeftRight, ArrowRight, CheckCircle2, DoorOpen, MessageCircle, RefreshCw, Search, Users } from 'lucide-react'
import { AuthHttpError, isPreview } from './authApi'
import { demoOfferedRoom } from './demoExchange'
import { chatParticipantName, offerChatTarget, type OfferChatTarget } from './OfferChat'
import { OfferedRoomPhotos } from './OfferedRoomPhotos'
import {
  generateMyOffers, isActiveOffer, loadMyOffers, loadOfferedRoom, offerTitle, participantName, replyToOffer,
  type ExchangeOffer, type OfferAnswer, type OfferedRoom, type OfferReply, type OfferRoomSummary,
} from './offersApi'
import './exchangeOffers.css'

const offerStatuses: Record<string, string> = {
  NA_CEKANJU: 'Čeka odgovore',
  POTVRDJENA: 'Potvrđena',
  ODBIJENA: 'Odbijena',
  OTKAZANA: 'Otkazana',
  REALIZOVANA: 'Realizovana',
}

const answerLabels: Record<OfferAnswer, string> = {
  CEKA_ODGOVOR: 'Čeka odgovor',
  PRIHVACENO: 'Prihvaćeno',
  ODBIJENO: 'Odbijeno',
}

const offerRefreshMs = 12000
const dinari = new Intl.NumberFormat('sr-Latn-RS', { maximumFractionDigits: 0 })
type OfferFilter = 'active' | 'history'
type OfferSelection = { filter: OfferFilter; id: number | null }

function filterFor(offer: ExchangeOffer): OfferFilter {
  return isActiveOffer(offer) ? 'active' : 'history'
}

export function OfferStatus({ status }: { status: string }) {
  return (
    <span className="offer-status" data-status={status}>{offerStatuses[status] ?? status}</span>
  )
}

function dormLabel(room: OfferRoomSummary) {
  return [room.nazivDoma, room.oznakaBloka].filter(Boolean).join(' · ')
}

function roomLabel(room: OfferRoomSummary | undefined, roomId: number) {
  return room ? `${dormLabel(room)}, soba ${room.brojSobe}` : `Soba #${roomId}`
}

function OfferedRoomSection({ offerId, summary, offeredBy }: {
  offerId: number
  summary: OfferRoomSummary | undefined
  offeredBy: string
}) {
  const [room, setRoom] = useState<OfferedRoom | null>(() => isPreview ? demoOfferedRoom(offerId) : null)
  const [error, setError] = useState('')
  const [loading, setLoading] = useState(!isPreview)
  const [revision, setRevision] = useState(0)
  const visibleRoom = room ?? summary

  useEffect(() => {
    if (isPreview) return
    let active = true
    loadOfferedRoom(offerId)
      .then((details) => { if (active) setRoom(details) })
      .catch((failure) => {
        if (active) setError(failure instanceof Error ? failure.message : 'Ponuđena soba trenutno nije dostupna.')
      })
      .finally(() => { if (active) setLoading(false) })
    return () => { active = false }
  }, [offerId, revision])

  function retry() {
    setError('')
    setLoading(true)
    setRevision((value) => value + 1)
  }

  return (
    <section className="offer-section" aria-labelledby="offered-room">
      <h3 id="offered-room"><DoorOpen size={17} aria-hidden="true" /> Soba u koju prelaziš</h3>
      {error && <p className="form-message error" role="alert">{error}</p>}
      {loading && !visibleRoom && <p className="room-muted" role="status">Učitavanje sobe…</p>}
      {visibleRoom && (
        <>
          <p className="offer-room-name">{dormLabel(visibleRoom)}</p>
          <dl className="offer-room-facts">
            {offeredBy && <div><dt>Sobu nudi</dt><dd>{offeredBy}</dd></div>}
            <div><dt>Broj sobe</dt><dd>{visibleRoom.brojSobe}</dd></div>
            <div><dt>Broj kreveta</dt><dd>{visibleRoom.brojKreveta}</dd></div>
          </dl>
          {room?.opis && <p className="room-muted">{room.opis}</p>}
          <OfferedRoomPhotos offerId={offerId} previewPhotos={room?.fotografije} />
        </>
      )}
      {error && (
        <button className="button button-outline" type="button" disabled={loading} onClick={retry}>
          Pokušaj ponovo
        </button>
      )}
    </section>
  )
}

type OpenChat = (target: OfferChatTarget, trigger: HTMLButtonElement) => void

function OfferDetail({ offer, studentId, studentName, reply, disabled, onReply, onOpenChat }: {
  offer: ExchangeOffer
  studentId: number
  studentName: string
  reply: OfferAnswer | undefined
  disabled: boolean
  onReply: (input: OfferReply) => Promise<void>
  onOpenChat: OpenChat
}) {
  const [confirmReject, setConfirmReject] = useState(false)
  const [saving, setSaving] = useState(false)
  const [error, setError] = useState('')
  const myTransfer = offer.prelasci.find((transfer) => transfer.studentId === studentId)
  const destination = myTransfer?.odredisnaSoba
  const offeredBy = myTransfer ? offer.prelasci
    .filter((transfer) => transfer.studentId !== studentId && transfer.polaznaSobaId === myTransfer.odredisnaSobaId)
    .map(participantName).filter(Boolean).join(', ') : ''
  const officialAnswer = myTransfer?.odgovor
  const myAnswer = officialAnswer && officialAnswer !== 'CEKA_ODGOVOR' ? officialAnswer : reply ?? officialAnswer
  const active = filterFor(offer) === 'active'
  const canReply = offer.status === 'NA_CEKANJU' && Boolean(myTransfer)
    && (!myAnswer || myAnswer === 'CEKA_ODGOVOR')
  const canComplete = offer.status === 'POTVRDJENA' && Boolean(myTransfer)

  async function submit(input: OfferReply) {
    if (disabled || saving || (!canReply && !canComplete)) return
    setError('')
    setSaving(true)
    try {
      await onReply(input)
      setConfirmReject(false)
    } catch (failure) {
      setError(failure instanceof Error ? failure.message : 'Odgovor nije sačuvan.')
    } finally {
      setSaving(false)
    }
  }

  function accept(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    const fields = new FormData(event.currentTarget)
    const amount = Number(fields.get('doplata') ?? 0)
    if (!Number.isSafeInteger(amount) || amount < 0) {
      setError('Unesi ceo nenegativan iznos doplate.')
      return
    }
    void submit({ prihvata: true, iznosDoplate: amount })
  }

  return (
    <section className="room-card offer-detail" aria-labelledby="offer-detail-title">
      <div className="room-card-header">
        <div>
          <h2 id="offer-detail-title">{offerTitle(offer, studentId)}</h2>
          <p className="room-muted">Ponuda #{offer.id}</p>
        </div>
        <OfferStatus status={offer.status} />
      </div>
      {offer.status === 'REALIZOVANA' && (
        <div className="offer-completed" role="status">
          <CheckCircle2 size={21} aria-hidden="true" />
          <div>
            <p>Razmena je realizovana.</p>
            <a className="button button-primary" href="#moja-soba">
              Pogledaj trenutnu sobu <ArrowRight size={16} aria-hidden="true" />
            </a>
          </div>
        </div>
      )}
      {offer.status === 'NA_CEKANJU' && myAnswer === 'PRIHVACENO' && (
        <p className="offer-waiting" role="status">Tvoj odgovor je zabeležen. Čekaju se odgovori ostalih učesnika.</p>
      )}
      {offer.status === 'POTVRDJENA' && (
        <p className="offer-waiting" role="status">Svi učesnici su prihvatili. Čeka se upis nove sobe.</p>
      )}
      {active && myTransfer && (
        <OfferedRoomSection key={offer.id} offerId={offer.id} summary={destination} offeredBy={offeredBy} />
      )}
      <section className="offer-section" aria-labelledby="offer-participants">
        <h3 id="offer-participants"><Users size={17} aria-hidden="true" /> Učesnici</h3>
        <ul className="offer-participants">
          {offer.prelasci.map((transfer, index) => {
            const answer = transfer.studentId === studentId ? myAnswer : transfer.odgovor
            const label = answer === 'CEKA_ODGOVOR' && !active ? 'Bez odgovora' : answer && answerLabels[answer]
            const amount = answer === 'PRIHVACENO' ? transfer.potvrdjenaDoplata : null
            return (
              <li key={transfer.studentId}>
                <div className="offer-participant-header">
                  <h4>{transfer.studentId === studentId ? `${studentName} (ti)`
                    : participantName(transfer) || chatParticipantName(index + 1)}</h4>
                  {label && <span className="room-muted">{label}</span>}
                </div>
                <dl className="offer-participant-rooms">
                  <div><dt>Nudi</dt><dd>{roomLabel(transfer.polaznaSoba, transfer.polaznaSobaId)}</dd></div>
                  <div><dt>Prelazi u</dt><dd>{roomLabel(transfer.odredisnaSoba, transfer.odredisnaSobaId)}</dd></div>
                  {amount != null && (
                    <div><dt>Potvrđena doplata</dt><dd>{amount > 0 ? `${dinari.format(amount)} RSD` : 'Bez doplate'}</dd></div>
                  )}
                </dl>
              </li>
            )
          })}
        </ul>
      </section>
      {myTransfer && (
        <div className="offer-section">
          <button className="button button-outline" type="button"
            onClick={(event) => onOpenChat(offerChatTarget(offer, studentId), event.currentTarget)}>
            <MessageCircle size={17} aria-hidden="true" /> Otvori grupni čet
          </button>
        </div>
      )}
      {error && <p className="form-message error" role="alert">{error}</p>}
      {canComplete && (
        <button type="button" className="button button-primary" disabled={disabled || saving}
          onClick={() => { void submit({ prihvata: true, iznosDoplate: 0 }) }}>
          {saving ? 'Upis sobe…' : 'Dovrši razmenu'}
        </button>
      )}
      {canReply && (
        <section className="offer-section" aria-labelledby="offer-reply-title">
          <h3 id="offer-reply-title">Tvoj odgovor</h3>
          {confirmReject ? (
            <>
              <p className="room-muted">Potvrdi da odbijaš ovu ponudu za razmenu.</p>
              <div className="room-form-actions offer-reply-actions">
                <button className="button button-outline" type="button" disabled={saving || disabled}
                  onClick={() => { void submit({ prihvata: false }) }}>
                  {saving ? 'Slanje…' : 'Potvrdi odbijanje'}
                </button>
                <button className="button button-outline" type="button" disabled={saving || disabled}
                  onClick={() => setConfirmReject(false)}>Otkaži</button>
              </div>
            </>
          ) : (
            <form className="room-form" onSubmit={accept}>
              <fieldset disabled={saving || disabled}>
                <label className="offer-amount">
                  Iznos doplate (RSD)
                  <input name="doplata" type="number" min="0" step="1" defaultValue={0} />
                </label>
                <div className="room-form-actions">
                  <button className="button button-primary" type="submit">
                    {saving ? 'Slanje…' : 'Prihvati ponudu'}
                  </button>
                  <button className="button button-outline" type="button" onClick={() => {
                    setError('')
                    setConfirmReject(true)
                  }}>Odbij ponudu</button>
                </div>
              </fieldset>
            </form>
          )}
        </section>
      )}
    </section>
  )
}

export function ExchangeOffersScreen({ studentId, studentName, onOpenChat, demoOffers, onDemoReply }: {
  studentId: number
  studentName: string
  onOpenChat: OpenChat
  demoOffers: ExchangeOffer[]
  onDemoReply: (offerId: number, reply: OfferReply) => ExchangeOffer
}) {
  const [remoteOffers, setRemoteOffers] = useState<ExchangeOffer[]>([])
  const [selection, setSelection] = useState<OfferSelection>({ filter: 'active', id: null })
  const [replies, setReplies] = useState<Partial<Record<number, OfferAnswer>>>({})
  const [loading, setLoading] = useState(!isPreview)
  const [saving, setSaving] = useState(false)
  const [error, setError] = useState('')
  const [notice, setNotice] = useState('')
  const [generating, setGenerating] = useState(false)
  const [generationError, setGenerationError] = useState('')
  const [revision, setRevision] = useState(0)
  const mutationPending = useRef(false)
  const requestEpoch = useRef(0)
  const offers = isPreview ? demoOffers : remoteOffers

  useEffect(() => {
    if (isPreview) return
    let active = true
    let reading = false

    async function load(manual = false) {
      if (reading || mutationPending.current) return
      reading = true
      const epoch = requestEpoch.current
      try {
        const items = await loadMyOffers()
        if (!active || epoch !== requestEpoch.current) return
        setRemoteOffers(items)
        setError('')
        setSelection((previous) => {
          const match = items.find((offer) => offer.id === previous.id)
          if (match) return { id: match.id, filter: filterFor(match) }
          const fallback = items.find((offer) => filterFor(offer) === previous.filter)
          return { ...previous, id: fallback?.id ?? null }
        })
      } catch (failure) {
        if (active && manual && epoch === requestEpoch.current) {
          setError(failure instanceof Error ? failure.message : 'Ponude trenutno nisu dostupne.')
        }
      } finally {
        reading = false
        if (active && manual) setLoading(false)
      }
    }

    void load(true)
    const timer = window.setInterval(() => {
      if (document.visibilityState !== 'hidden') void load()
    }, offerRefreshMs)
    function reloadOnFocus() { void load() }
    window.addEventListener('focus', reloadOnFocus)
    return () => {
      active = false
      window.clearInterval(timer)
      window.removeEventListener('focus', reloadOnFocus)
    }
  }, [revision])

  function refresh(clearNotice = true) {
    setError('')
    setGenerationError('')
    if (clearNotice) setNotice('')
    setLoading(true)
    setRevision((value) => value + 1)
  }

  async function generateOffers() {
    if (mutationPending.current || loading) return
    mutationPending.current = true
    requestEpoch.current += 1
    setGenerating(true)
    setGenerationError('')
    setNotice('')
    try {
      await generateMyOffers(studentId)
      setNotice('Pretraga ponuda je završena. Proveri aktivne ponude.')
      refresh(false)
    } catch (failure) {
      setGenerationError(failure instanceof Error ? failure.message : 'Pretraga ponuda nije uspela.')
    } finally {
      mutationPending.current = false
      setGenerating(false)
    }
  }

  const activeOffers = offers.filter((offer) => filterFor(offer) === 'active')
  const finishedOffers = offers.filter((offer) => filterFor(offer) === 'history')
    .sort((first, second) => second.id - first.id)
  const shown = selection.filter === 'active' ? activeOffers : finishedOffers
  const selected = shown.find((offer) => offer.id === selection.id) ?? shown[0]

  function chooseFilter(filter: OfferFilter) {
    if (filter === selection.filter) return
    setNotice('')
    const first = filter === 'active' ? activeOffers[0] : finishedOffers[0]
    setSelection({ id: first?.id ?? null, filter })
  }

  async function respond(offer: ExchangeOffer, input: OfferReply) {
    if (mutationPending.current) return
    mutationPending.current = true
    requestEpoch.current += 1
    setSaving(true)
    setNotice('')
    const answer = input.prihvata ? 'PRIHVACENO' : 'ODBIJENO'
    try {
      let updated: ExchangeOffer | null = null
      let conflict: AuthHttpError | null = null
      try {
        updated = isPreview ? onDemoReply(offer.id, input) : await replyToOffer(offer.id, input, studentId)
      } catch (failure) {
        if (!(failure instanceof AuthHttpError) || failure.status !== 409) throw failure
        conflict = failure
      }
      if (updated && !isPreview) {
        const responseOffer = updated
        setRemoteOffers((current) => current.map((item) => item.id === offer.id ? responseOffer : item))
      }
      if (!isPreview) {
        try {
          const latest = await loadMyOffers()
          setRemoteOffers(latest)
          updated = latest.find((item) => item.id === offer.id) ?? null
        } catch {
          if (!updated && !conflict) {
            setNotice('Odgovor je poslat. Spisak ponuda trenutno nije dostupan.')
            return
          }
        }
      }
      if (updated) setSelection({ id: updated.id, filter: filterFor(updated) })
      if (conflict) {
        const saved = updated?.prelasci.find((transfer) => transfer.studentId === studentId)?.odgovor === answer
        if (!saved) {
          if (!updated || isActiveOffer(updated)) throw conflict
          setNotice('Ponuda je u međuvremenu zatvorena. Pogledaj njen status u istoriji.')
          return
        }
      }
      if (updated?.status === 'OTKAZANA') {
        setNotice('Ponuda je otkazana jer se promenio zahtev ili raspored soba.')
        return
      }
      if (!isPreview) setReplies((current) => ({ ...current, [offer.id]: answer }))
      if (updated?.status !== 'REALIZOVANA') {
        setNotice(input.prihvata ? 'Prihvatanje je zabeleženo.' : 'Ponuda je odbijena.')
      }
    } finally {
      mutationPending.current = false
      setSaving(false)
    }
  }

  return (
    <section className="room-screen offer-screen" aria-labelledby="offers-title">
      <a className="back-link" href="#profil"><ArrowLeft size={16} aria-hidden="true" /> Moj profil</a>
      <div className="offer-screen-heading">
        <h1 id="offers-title">Moje ponude</h1>
        {!isPreview && (
          <div className="offer-screen-actions">
            <button className="button button-outline" type="button" onClick={() => refresh()}
              disabled={loading || saving || generating}>
              <RefreshCw size={16} aria-hidden="true" /> Osveži ponude
            </button>
            <button className="button button-primary" type="button" onClick={generateOffers}
              disabled={loading || saving || generating}>
              <Search size={16} aria-hidden="true" /> {generating ? 'Pretraga…' : 'Pronađi ponude'}
            </button>
          </div>
        )}
      </div>
      {isPreview && <p className="room-muted room-demo">Probni prikaz. Promene važe dok si u probnom profilu.</p>}
      {error && <p className="form-message error" role="alert">{error}</p>}
      {generationError && <p className="form-message error" role="alert">{generationError}</p>}
      {notice && <p className="form-message success" role="status">{notice}</p>}
      <div className="offer-filters" role="group" aria-label="Prikaži ponude">
        <button type="button" aria-pressed={selection.filter === 'active'}
          disabled={saving} onClick={() => chooseFilter('active')}>
          Aktivne <span>{activeOffers.length}</span>
        </button>
        <button type="button" aria-pressed={selection.filter === 'history'}
          disabled={saving} onClick={() => chooseFilter('history')}>
          Istorija <span>{finishedOffers.length}</span>
        </button>
      </div>
      {loading && <p className="room-muted offer-loading" role="status">Učitavanje ponuda…</p>}
      {selected ? (
        <div className="room-grid offers-grid">
          <section className="room-card" aria-labelledby="offer-list-title">
            <h2 id="offer-list-title"><ArrowLeftRight size={21} aria-hidden="true" />
              {selection.filter === 'active' ? 'Predlozi razmene' : 'Završene ponude'}
            </h2>
            <ul className="offers-list">
              {shown.map((offer) => (
                <li className="offer-list-item" key={offer.id}>
                  <button className="offer-choice" type="button" aria-pressed={offer.id === selected.id}
                    disabled={saving} onClick={() => {
                      setNotice('')
                      setSelection({ filter: selection.filter, id: offer.id })
                    }}>
                    <span>
                      <strong>{offerTitle(offer, studentId)}</strong>
                      <span className="offer-count">#{offer.id} · {offer.prelasci.length} učesnika</span>
                    </span>
                    <OfferStatus status={offer.status} />
                  </button>
                  {offer.prelasci.some((transfer) => transfer.studentId === studentId) && (
                    <button type="button" className="offer-chat-shortcut"
                      aria-label={`Otvori grupni čet za ponudu ${offer.id}`}
                      onClick={(event) => onOpenChat(offerChatTarget(offer, studentId), event.currentTarget)}>
                      <MessageCircle size={18} aria-hidden="true" />
                    </button>
                  )}
                </li>
              ))}
            </ul>
          </section>
          <OfferDetail key={selected.id} offer={selected} studentId={studentId} studentName={studentName}
            reply={replies[selected.id]} disabled={loading || saving || generating || Boolean(error)}
            onReply={(input) => respond(selected, input)} onOpenChat={onOpenChat} />
        </div>
      ) : !loading && !error && (
        <div className="room-card offers-empty">
          <p>{selection.filter === 'active' ? 'Trenutno nema aktivnih ponuda za razmenu.' : 'Još nema završenih ponuda.'}</p>
          {selection.filter === 'active' &&
            <a className="button button-primary" href="#moji-zahtevi">Pogledaj moje zahteve</a>}
        </div>
      )}
    </section>
  )
}
