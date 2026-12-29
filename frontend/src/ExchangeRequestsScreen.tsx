import { useEffect, useRef, useState, type FormEvent } from 'react'
import { ArrowLeft, ArrowRight, Building2, ClipboardList, Plus, RefreshCw } from 'lucide-react'
import { AuthHttpError, isPreview } from './authApi'
import { demoDormOptions, dormName } from './dormOptions'
import {
  createExchangeRequest, loadExchangeRequests, withdrawExchangeRequest,
  type ExchangeRequest, type ExchangeRequestInput,
} from './exchangeRequestsApi'
import { loadCurrentRoom, loadDorms, type DormOption } from './roomApi'
import './exchangeRequests.css'

type RequestScreenData = {
  requests: ExchangeRequest[]
  dorms: DormOption[]
  hasRoom: boolean
}

const emptyDraft = { dom: '', beds: '', surcharge: false }

function RequestItem({ request, dorm, disabled, confirming, withdrawing, onAsk, onCancel, onConfirm, onRepeat }: {
  request: ExchangeRequest
  dorm: DormOption | undefined
  disabled: boolean
  confirming: boolean
  withdrawing: boolean
  onAsk: () => void
  onCancel: () => void
  onConfirm: () => void
  onRepeat: (() => void) | undefined
}) {
  const active = request.status === 'AKTIVAN'
  const statusLabel = active ? 'Aktivan' : request.status === 'ZATVOREN' ? 'Zatvoren' : request.status

  return (
    <li className="exchange-request">
      <div className="exchange-request-top">
        <h3><Building2 size={16} aria-hidden="true" />
          {dorm ? dormName(dorm) : `Dom #${request.zeljeniDomId}`}
        </h3>
        <span className={active ? 'exchange-status active' : 'exchange-status'}>{statusLabel}</span>
      </div>
      <dl className="exchange-details">
        <div><dt>Željeni broj kreveta</dt><dd>{request.zeljeniBrojKreveta}</dd></div>
        <div><dt>Doplata</dt><dd>{request.spremanDaDoplati ? 'Moguća' : 'Bez doplate'}</dd></div>
      </dl>
      {active && (confirming ? (
        <div className="exchange-confirm">
          <p>Potvrdi da povlačiš zahtev za zamenu.</p>
          <div className="exchange-actions">
            <button className="button button-outline" type="button" onClick={onConfirm} disabled={disabled}>
              {withdrawing ? 'Povlačenje…' : 'Potvrdi povlačenje'}
            </button>
            <button className="button button-outline" type="button" onClick={onCancel} disabled={disabled}>Otkaži</button>
          </div>
        </div>
      ) : (
        <button className="button button-outline exchange-withdraw" type="button" onClick={onAsk} disabled={disabled}>
          Povuci zahtev
        </button>
      ))}
      {!active && onRepeat && (
        <button className="button button-outline exchange-withdraw" type="button" onClick={onRepeat} disabled={disabled}>
          Ponovi zahtev
        </button>
      )}
    </li>
  )
}

export function ExchangeRequestsScreen({ studentId, demoRequests, demoHasRoom, onDemoRequestsChange }: {
  studentId: number
  demoRequests: ExchangeRequest[]
  demoHasRoom: boolean
  onDemoRequestsChange: (items: ExchangeRequest[]) => void
}) {
  const [remoteData, setRemoteData] = useState<RequestScreenData | null>(null)
  const data = isPreview ? { requests: demoRequests, dorms: demoDormOptions, hasRoom: demoHasRoom } : remoteData
  const [draft, setDraft] = useState(emptyDraft)
  const [repeatedFrom, setRepeatedFrom] = useState<number | null>(null)
  const dormInput = useRef<HTMLSelectElement>(null)
  const [loading, setLoading] = useState(!isPreview)
  const [loadError, setLoadError] = useState('')
  const [createError, setCreateError] = useState('')
  const [withdrawError, setWithdrawError] = useState('')
  const [notice, setNotice] = useState('')
  const [revision, setRevision] = useState(0)
  const [operation, setOperation] = useState<'create' | number | null>(null)
  const [confirmingId, setConfirmingId] = useState<number | null>(null)

  useEffect(() => {
    if (isPreview) return
    let active = true
    Promise.all([loadExchangeRequests(), loadDorms(), loadCurrentRoom()])
      .then(([requests, dorms, room]) => {
        if (active) setRemoteData({ requests, dorms, hasRoom: Boolean(room) })
      })
      .catch((failure) => {
        if (active) setLoadError(failure instanceof Error ? failure.message : 'Zahtevi trenutno nisu dostupni.')
      })
      .finally(() => { if (active) setLoading(false) })
    return () => { active = false }
  }, [revision])

  function refresh() {
    setLoading(true)
    setLoadError('')
    setRevision((value) => value + 1)
  }

  const disabled = loading || Boolean(loadError) || operation !== null

  async function create(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    if (disabled || !data?.hasRoom) return
    const input: ExchangeRequestInput = {
      zeljeniDomId: Number(draft.dom),
      zeljeniBrojKreveta: Number(draft.beds),
      spremanDaDoplati: draft.surcharge,
    }
    setOperation('create')
    setNotice('')
    setCreateError('')
    try {
      if (isPreview) {
        onDemoRequestsChange([
          { id: (demoRequests[0]?.id ?? 0) + 1, status: 'AKTIVAN', ...input },
          ...demoRequests,
        ])
      } else {
        await createExchangeRequest(input, studentId)
        refresh()
      }
      setDraft(emptyDraft)
      setRepeatedFrom(null)
      setNotice('Zahtev je poslat.')
    } catch (failure) {
      setCreateError(failure instanceof Error ? failure.message : 'Zahtev nije poslat.')
    } finally {
      setOperation(null)
    }
  }

  async function withdraw(id: number) {
    if (disabled || confirmingId !== id) return
    setOperation(id)
    setNotice('')
    setWithdrawError('')
    try {
      if (isPreview) {
        onDemoRequestsChange(demoRequests.map((request) =>
          request.id === id ? { ...request, status: 'ZATVOREN' } : request))
      } else {
        await withdrawExchangeRequest(id, studentId)
        refresh()
      }
      setConfirmingId(null)
      setNotice('Zahtev je povučen.')
    } catch (failure) {
      if (failure instanceof AuthHttpError && (failure.status === 404 || failure.status === 409)) {
        try {
          const requests = await loadExchangeRequests()
          setRemoteData((current) => current && { ...current, requests })
          const latest = requests.find((request) => request.id === id)
          if (latest?.status === 'ZATVOREN') {
            setConfirmingId(null)
            setNotice('Zahtev je već zatvoren.')
            return
          }
        } catch {
          // Keep the failed action visible when the refresh is unavailable.
        }
      }
      setWithdrawError(failure instanceof Error ? failure.message : 'Zahtev nije povučen.')
    } finally {
      setOperation(null)
    }
  }

  function repeat(request: ExchangeRequest) {
    setDraft({
      dom: String(request.zeljeniDomId),
      beds: String(request.zeljeniBrojKreveta),
      surcharge: request.spremanDaDoplati,
    })
    setCreateError('')
    setNotice('')
    setRepeatedFrom(request.id)
    dormInput.current?.scrollIntoView({ block: 'center', behavior: 'instant' })
    dormInput.current?.focus({ preventScroll: true })
  }

  return (
    <section className="room-screen exchange-screen" aria-labelledby="exchange-title">
      <a className="back-link" href="#profil"><ArrowLeft size={16} aria-hidden="true" /> Moj profil</a>
      <div className="offer-screen-heading">
        <h1 id="exchange-title">Moji zahtevi</h1>
        {data?.requests.some((request) => request.status === 'AKTIVAN') && (
          <a className="button button-outline" href="#moje-ponude">Pogledaj ponude <ArrowRight size={16} aria-hidden="true" /></a>
        )}
      </div>
      {isPreview && <p className="room-muted room-demo">Probni prikaz. Zahtevi važe dok si u probnom profilu.</p>}
      {notice && <p className="form-message success" role="status">{notice}</p>}
      {loadError && (
        <div className="exchange-load-error">
          <p className="form-message error" role="alert">{loadError}</p>
          <button className="button button-outline" type="button" onClick={refresh}>Pokušaj ponovo</button>
        </div>
      )}
      {!data && loading && <p className="room-muted" role="status">Učitavanje zahteva…</p>}
      {data && (
        <div className="room-grid exchange-grid">
          <section className="room-card" aria-labelledby="exchange-new">
            <h2 id="exchange-new"><Plus size={21} aria-hidden="true" />
              {repeatedFrom === null ? 'Novi zahtev' : 'Ponovi zahtev'}
            </h2>
            {!data.hasRoom ? (
              <>
                <p className="exchange-empty">Evidentiraj trenutnu sobu da bi poslala zahtev za razmenu.</p>
                <a className="button button-primary" href="#moja-soba">Idi na Moju sobu</a>
              </>
            ) : data.dorms.length === 0 ? (
              <p className="exchange-empty">Trenutno nema domova za izbor.</p>
            ) : (
              <form className="room-form" onSubmit={create}>
                {repeatedFrom !== null && (
                  <p className="room-muted" role="status">Proveri preuzete podatke i pošalji novi zahtev.</p>
                )}
                {createError && <p className="form-message error" role="alert">{createError}</p>}
                <fieldset disabled={disabled}>
                  <label>
                    Željeni dom
                    <select name="dom" ref={dormInput} value={draft.dom} required
                      onChange={(event) => setDraft({ ...draft, dom: event.target.value })}>
                      <option value="" disabled>Izaberi dom</option>
                      {data.dorms.map((dorm) => <option key={dorm.id} value={dorm.id}>{dormName(dorm)}</option>)}
                    </select>
                  </label>
                  <label>
                    Željeni broj kreveta
                    <input name="brojKreveta" type="number" min="1" step="1" value={draft.beds} required
                      onChange={(event) => setDraft({ ...draft, beds: event.target.value })} />
                  </label>
                  <label className="exchange-checkbox">
                    <input name="doplata" type="checkbox" checked={draft.surcharge}
                      onChange={(event) => setDraft({ ...draft, surcharge: event.target.checked })} />
                    <span>Mogu da doplatim</span>
                  </label>
                  <div className="room-form-actions">
                    <button className="button button-primary" type="submit">
                      {operation === 'create' ? 'Slanje…' : 'Pošalji zahtev'}
                    </button>
                    {repeatedFrom !== null && (
                      <button className="button button-outline" type="button" onClick={() => {
                        setRepeatedFrom(null)
                        setDraft(emptyDraft)
                        setCreateError('')
                      }}>Obriši obrazac</button>
                    )}
                  </div>
                </fieldset>
              </form>
            )}
          </section>
          <section className="room-card" aria-labelledby="exchange-list" aria-busy={loading}>
            <div className="room-card-header">
              <h2 id="exchange-list"><ClipboardList size={21} aria-hidden="true" /> Zahtevi za zamenu</h2>
              {!isPreview && (
                <button type="button" className="button button-outline" disabled={disabled} onClick={refresh}>
                  <RefreshCw size={15} aria-hidden="true" /> Osveži
                </button>
              )}
            </div>
            {withdrawError && <p className="form-message error" role="alert">{withdrawError}</p>}
            {data.requests.length === 0 ? (
              <p className="exchange-empty">Još nemaš zahteva za zamenu.</p>
            ) : (
              <ul className="exchange-list">
                {data.requests.map((request) => {
                  const dorm = data.dorms.find((option) => option.id === request.zeljeniDomId)
                  return <RequestItem key={request.id} request={request}
                    dorm={dorm}
                    disabled={disabled} confirming={confirmingId === request.id}
                    withdrawing={operation === request.id}
                    onAsk={() => {
                      setConfirmingId(request.id)
                      setWithdrawError('')
                    }}
                    onCancel={() => setConfirmingId(null)}
                    onConfirm={() => { void withdraw(request.id) }}
                    onRepeat={dorm && data.hasRoom ? () => repeat(request) : undefined} />
                })}
              </ul>
            )}
          </section>
        </div>
      )}
    </section>
  )
}
