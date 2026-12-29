import { useEffect, useState } from 'react'
import { ArrowLeft, MessageCircle, RefreshCw } from 'lucide-react'
import { isPreview } from './authApi'
import { OfferStatus } from './ExchangeOffersScreen'
import { offerChatTarget, type OfferChatTarget } from './OfferChat'
import type { ChatWindow } from './ChatWorkspace'
import { loadMyOffers, offerTitle, type ExchangeOffer } from './offersApi'
import './conversations.css'

export function ConversationsScreen({ studentId, demoOffers, chats, onOpenChat }: {
  studentId: number
  demoOffers: ExchangeOffer[]
  chats: ChatWindow[]
  onOpenChat: (target: OfferChatTarget, trigger: HTMLButtonElement) => void
}) {
  const [remoteOffers, setRemoteOffers] = useState<ExchangeOffer[]>([])
  const [loading, setLoading] = useState(!isPreview)
  const [error, setError] = useState('')
  const [revision, setRevision] = useState(0)
  const offers = isPreview ? demoOffers : remoteOffers
  const openChats = new Map(chats.map((chat) => [chat.offerId, chat]))
  const conversations = offers.filter((offer) =>
    offer.prelasci.some((transfer) => transfer.studentId === studentId))
    .sort((first, second) => (openChats.get(second.id)?.unread ?? 0) - (openChats.get(first.id)?.unread ?? 0))

  useEffect(() => {
    if (isPreview) return
    let active = true
    loadMyOffers()
      .then((items) => { if (active) setRemoteOffers(items) })
      .catch((failure: unknown) => {
        if (active) setError(failure instanceof Error ? failure.message : 'Razgovori trenutno nisu dostupni.')
      })
      .finally(() => { if (active) setLoading(false) })
    return () => { active = false }
  }, [revision])

  function refresh() {
    setLoading(true)
    setError('')
    setRevision((value) => value + 1)
  }

  return (
    <section className="room-screen conversations-screen" aria-labelledby="conversations-title">
      <a className="back-link" href="#profil"><ArrowLeft size={16} aria-hidden="true" /> Moj profil</a>
      <div className="offer-screen-heading">
        <h1 id="conversations-title">Razgovori</h1>
        {!isPreview && (
          <button type="button" className="button button-outline" onClick={refresh} disabled={loading}>
            <RefreshCw size={16} aria-hidden="true" /> Osveži
          </button>
        )}
      </div>
      {error && <p className="form-message error" role="alert">{error}</p>}
      {loading && <p className="room-muted offer-loading" role="status">Učitavanje razgovora…</p>}
      {conversations.length > 0 ? (
        <ul className="conversation-list">
          {conversations.map((offer) => {
            const opened = openChats.get(offer.id)
            return (
              <li className="room-card conversation-card" key={offer.id}>
                <div className="conversation-card-info">
                  <h2><MessageCircle size={19} aria-hidden="true" /> {offerTitle(offer, studentId)}</h2>
                  <p className="room-muted">
                    #{offer.id} · {offer.prelasci.length} učesnika
                    {opened && (opened.unread > 0 ? ` · Nove poruke: ${opened.unread}` : ' · Čet otvoren')}
                  </p>
                  <OfferStatus status={offer.status} />
                </div>
                <button type="button" className="button button-outline"
                  aria-label={`Otvori grupni čet za ponudu ${offer.id}`}
                  onClick={(event) => onOpenChat(offerChatTarget(offer, studentId), event.currentTarget)}>
                  Otvori čet
                </button>
              </li>
            )
          })}
        </ul>
      ) : !loading && !error && (
        <div className="room-card offers-empty">
          <p>Razgovor možeš da otvoriš kada dobiješ ponudu za razmenu.</p>
          <a className="button button-primary" href="#moje-ponude">Pogledaj ponude</a>
        </div>
      )}
    </section>
  )
}
