import { useEffect, useState } from 'react'
import { ArrowRight, ArrowLeftRight, ClipboardList, DoorOpen, MessagesSquare } from 'lucide-react'
import { isPreview } from './authApi'
import type { DemoExchange } from './demoExchange'
import { loadExchangeRequests, type ExchangeRequest } from './exchangeRequestsApi'
import { loadMyOffers, type ExchangeOffer } from './offersApi'
import { loadCurrentRoom, type Room } from './roomApi'

const profileLinks = [
  { href: '#moja-soba', title: 'Moja soba', icon: DoorOpen },
  { href: '#moji-zahtevi', title: 'Moji zahtevi', icon: ClipboardList },
  { href: '#moje-ponude', title: 'Moje ponude', icon: ArrowLeftRight },
  { href: '#razgovori', title: 'Razgovori', icon: MessagesSquare },
]

const loading = 'Učitavanje…'
const unavailable = 'Trenutno nedostupno'

function requestSummary(requests: ExchangeRequest[]) {
  const count = requests.filter((request) => request.status === 'AKTIVAN').length
  return count === 1 ? '1 aktivan zahtev' : count > 1 ? `${count} aktivnih zahteva` : 'Nema aktivnih zahteva'
}

function offerSummary(offers: ExchangeOffer[]) {
  const count = offers.filter((offer) => offer.status === 'NA_CEKANJU').length
  return count > 0 ? `Na čekanju: ${count}` : 'Nema ponuda na čekanju'
}

function roomSummary(room: Room | null) {
  return room ? `Soba ${room.brojSobe}` : 'Evidentiraj sobu'
}

export function ProfileOverview({ demoExchange, openChatCount }: {
  demoExchange: DemoExchange | null
  openChatCount: number
}) {
  const [remoteSummaries, setRemoteSummaries] = useState([loading, loading, loading])
  const summaries = demoExchange ? [
    roomSummary(demoExchange.room),
    requestSummary(demoExchange.requests),
    offerSummary(demoExchange.offers),
  ] : remoteSummaries
  const cardSummaries = [...summaries, openChatCount > 0 ? `Otvorenih: ${openChatCount}` : 'Razgovori uz ponude']

  useEffect(() => {
    if (isPreview) return
    let active = true
    void Promise.allSettled([
      loadCurrentRoom().then(roomSummary),
      loadExchangeRequests().then(requestSummary),
      loadMyOffers().then(offerSummary),
    ]).then((results) => {
      if (active) setRemoteSummaries(results.map((result) => result.status === 'fulfilled' ? result.value : unavailable))
    })
    return () => { active = false }
  }, [])

  return (
    <nav className="profile-actions" aria-label="Pregled razmene">
      {profileLinks.map(({ href, title, icon: Icon }, index) => (
        <a className="profile-action-card" href={href} key={href}>
          <div className="profile-action-icon"><Icon size={19} aria-hidden="true" /></div>
          <ArrowRight className="profile-action-arrow" size={16} aria-hidden="true" />
          <strong>{title}</strong>
          <span>{cardSummaries[index]}</span>
        </a>
      ))}
    </nav>
  )
}
