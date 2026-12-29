import { AuthHttpError, checkApiResponse, springRequest, studentCsrfToken } from './authApi'
import type { RoomPhoto } from './roomApi'

export type OfferAnswer = 'CEKA_ODGOVOR' | 'PRIHVACENO' | 'ODBIJENO'

export type OfferRoomSummary = {
  nazivDoma: string
  oznakaBloka: string | null
  brojSobe: string
  brojKreveta: number
}

export type OfferTransfer = {
  studentId: number
  polaznaSobaId: number
  odredisnaSobaId: number
  odgovor?: OfferAnswer
  ime?: string
  prezime?: string
  polaznaSoba?: OfferRoomSummary
  odredisnaSoba?: OfferRoomSummary
  potvrdjenaDoplata?: number | null
}

export type ExchangeOffer = {
  id: number
  status: string
  prelasci: OfferTransfer[]
}

export type OfferedRoom = OfferRoomSummary & {
  id: number
  opis: string | null
  fotografije?: RoomPhoto[]
}

export type OfferReply =
  | { prihvata: true; iznosDoplate: number }
  | { prihvata: false }

const offersPath = '/api/v1/ponude'
const jsonHeaders = { Accept: 'application/json' }

export function isActiveOffer(offer: ExchangeOffer) {
  return offer.status === 'NA_CEKANJU' || offer.status === 'POTVRDJENA'
}

export function participantName(transfer: OfferTransfer) {
  return [transfer.ime, transfer.prezime].filter((part) => typeof part === 'string')
    .join(' ').trim()
}

export function offerTitle(offer: ExchangeOffer, studentId: number) {
  const others = offer.prelasci.filter((transfer) => transfer.studentId !== studentId)
  const name = others.length === 1 ? participantName(others[0]) : ''
  if (name) return `Razmena · ${name}`
  return offer.prelasci.length === 2 ? 'Direktna razmena' : `Grupna razmena · ${offer.prelasci.length} učesnika`
}

function isExchangeOffer(value: unknown): value is ExchangeOffer {
  if (!value || typeof value !== 'object') return false
  const offer = value as Partial<ExchangeOffer>
  return Number.isSafeInteger(offer.id) && typeof offer.status === 'string'
    && Array.isArray(offer.prelasci)
    && offer.prelasci.every((transfer) => transfer && Number.isSafeInteger(transfer.studentId))
}

export async function loadMyOffers(): Promise<ExchangeOffer[]> {
  const response = await springRequest(offersPath + '/moje', { headers: jsonHeaders })
  checkApiResponse(response, 'Ponude trenutno nisu dostupne.')
  const offers: unknown = await response.json()
  if (!Array.isArray(offers) || !offers.every(isExchangeOffer)) {
    throw new Error('Spisak ponuda nije u očekivanom formatu.')
  }
  const unique = new Map<number, ExchangeOffer>()
  for (const offer of offers) {
    const existing = unique.get(offer.id)
    if (!existing || isActiveOffer(existing) || offer.status === 'REALIZOVANA') unique.set(offer.id, offer)
  }
  return [...unique.values()].sort((first, second) =>
    first.prelasci.length - second.prelasci.length || first.id - second.id)
}

export async function generateMyOffers(studentId: number): Promise<void> {
  const response = await springRequest(offersPath + '/generisi', {
    method: 'POST',
    headers: { ...jsonHeaders, 'X-CSRF-TOKEN': await studentCsrfToken(studentId) },
  })
  if (response.status === 404 || response.status === 405) {
    throw new Error('Ručna pretraga ponuda nije dostupna u ovoj verziji servera.')
  }
  checkApiResponse(response, 'Pretraga ponuda nije završena. Pokušaj ponovo.')
}

export async function loadOfferedRoom(offerId: number): Promise<OfferedRoom> {
  const response = await springRequest(`${offersPath}/${offerId}/soba?saFotografijama=false`, { headers: jsonHeaders })
  checkApiResponse(response, 'Podaci o ponuđenoj sobi trenutno nisu dostupni.')
  return response.json()
}

export async function loadOfferedRoomPhotos(offerId: number): Promise<RoomPhoto[]> {
  const response = await springRequest(`${offersPath}/${offerId}/fotografije`, { headers: jsonHeaders })
  checkApiResponse(response, 'Fotografije ponuđene sobe trenutno nisu dostupne.')
  const photos: unknown = await response.json()
  if (!Array.isArray(photos)) throw new Error('Spisak fotografija nije u očekivanom formatu.')
  return photos
}

export async function replyToOffer(offerId: number, reply: OfferReply, studentId: number): Promise<ExchangeOffer | null> {
  const response = await springRequest(`${offersPath}/${offerId}/odgovor`, {
    method: 'POST',
    headers: {
      ...jsonHeaders,
      'Content-Type': 'application/json',
      'X-CSRF-TOKEN': await studentCsrfToken(studentId),
    },
    body: JSON.stringify(reply),
  })
  if (response.status === 409) {
    throw new AuthHttpError(409, 'Odgovor nije sačuvan jer su se ponuda, zahtevi ili raspored soba promenili.')
  }
  if (response.status === 400) {
    throw new Error('Proveri iznos doplate i da li si predvidela doplatu u zahtevu za zamenu.')
  }
  checkApiResponse(response, 'Odgovor na ponudu nije sačuvan.')
  const offer: unknown = await response.json().catch(() => null)
  return isExchangeOffer(offer) && offer.id === offerId ? offer : null
}
