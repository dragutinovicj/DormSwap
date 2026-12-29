import type { ExchangeRequest } from './exchangeRequestsApi'
import type { ExchangeOffer, OfferedRoom, OfferAnswer, OfferReply } from './offersApi'
import type { Room } from './roomApi'

export type DemoExchange = {
  offers: ExchangeOffer[]
  requests: ExchangeRequest[]
  room: Room | null
}

const offeredRooms: Record<number, OfferedRoom & { domId: number }> = {
  1: {
    id: 2, domId: 2, nazivDoma: 'Studentski grad', oznakaBloka: 'Dom II', brojSobe: '205',
    brojKreveta: 2, opis: 'Soba gleda na dvorište.',
  },
  2: {
    id: 3, domId: 3, nazivDoma: 'Karaburma', oznakaBloka: null, brojSobe: '304',
    brojKreveta: 3, opis: 'Soba na trećem spratu.',
  },
}

const demoRooms = new Map<number, OfferedRoom>([
  [1, { id: 1, nazivDoma: 'Studentski grad', oznakaBloka: 'Dom I', brojSobe: '109', brojKreveta: 2, opis: null }],
  [2, offeredRooms[1]],
  [3, offeredRooms[2]],
  [4, { id: 4, nazivDoma: 'Patris Lumumba', oznakaBloka: null, brojSobe: '216', brojKreveta: 2, opis: null }],
  [7, { id: 7, nazivDoma: 'Studentski grad', oznakaBloka: 'Dom III', brojSobe: '312', brojKreveta: 2, opis: null }],
])

export function demoOfferedRoom(offerId: number): OfferedRoom | null {
  return offeredRooms[offerId] ?? null
}

export function createDemoExchange(studentId: number): DemoExchange {
  const offers: ExchangeOffer[] = [
    {
      id: 1, status: 'NA_CEKANJU',
      prelasci: [
        { studentId, polaznaSobaId: 1, odredisnaSobaId: 2, odgovor: 'CEKA_ODGOVOR' },
        { studentId: 21, polaznaSobaId: 2, odredisnaSobaId: 1, odgovor: 'PRIHVACENO', ime: 'Marko', prezime: 'Jović', potvrdjenaDoplata: 1200 },
      ],
    },
    {
      id: 2, status: 'NA_CEKANJU',
      prelasci: [
        { studentId, polaznaSobaId: 1, odredisnaSobaId: 3, odgovor: 'CEKA_ODGOVOR' },
        { studentId: 22, polaznaSobaId: 3, odredisnaSobaId: 4, odgovor: 'CEKA_ODGOVOR', ime: 'Milica', prezime: 'Petrović' },
        { studentId: 23, polaznaSobaId: 4, odredisnaSobaId: 1, odgovor: 'CEKA_ODGOVOR', ime: 'Nikola', prezime: 'Ilić' },
      ],
    },
    {
      id: 3, status: 'OTKAZANA',
      prelasci: [
        { studentId, polaznaSobaId: 1, odredisnaSobaId: 7, odgovor: 'CEKA_ODGOVOR' },
        { studentId: 24, polaznaSobaId: 7, odredisnaSobaId: 1, odgovor: 'CEKA_ODGOVOR', ime: 'Jelena', prezime: 'Pavlović' },
      ],
    },
  ]
  return {
    room: null,
    requests: [],
    offers: offers.map((offer) => ({
      ...offer,
      prelasci: offer.prelasci.map((transfer) => ({
        ...transfer,
        polaznaSoba: demoRooms.get(transfer.polaznaSobaId),
        odredisnaSoba: demoRooms.get(transfer.odredisnaSobaId),
      })),
    })),
  }
}

export function answerDemoOffer(
  demo: DemoExchange, offerId: number, studentId: number, reply: OfferReply,
): { next: DemoExchange; offer: ExchangeOffer } {
  const current = demo.offers.find((offer) => offer.id === offerId)
  if (!current || current.status !== 'NA_CEKANJU') throw new Error('Ponuda više ne čeka odgovor.')

  const odgovor: OfferAnswer = reply.prihvata ? 'PRIHVACENO' : 'ODBIJENO'
  const prelasci = current.prelasci.map((transfer) =>
    transfer.studentId === studentId
      ? { ...transfer, odgovor, potvrdjenaDoplata: reply.prihvata ? reply.iznosDoplate : null }
      : transfer)
  const completed = prelasci.every((transfer) => transfer.odgovor === 'PRIHVACENO')
  const offer: ExchangeOffer = {
    ...current,
    prelasci,
    status: completed ? 'REALIZOVANA' : reply.prihvata ? 'NA_CEKANJU' : 'ODBIJENA',
  }
  const destination = completed ? offeredRooms[offerId] : undefined
  const matchedRequest = destination && demo.requests.find((request) =>
    request.status === 'AKTIVAN' && request.zeljeniDomId === destination.domId
    && request.zeljeniBrojKreveta === destination.brojKreveta)
  const room = destination ? {
    id: destination.id,
    domId: destination.domId,
    brojSobe: destination.brojSobe,
    brojKreveta: destination.brojKreveta,
    opis: destination.opis,
  } : demo.room
  return {
    offer,
    next: {
      room,
      requests: demo.requests.map((request) =>
        request.id === matchedRequest?.id ? { ...request, status: 'ZATVOREN' } : request),
      offers: demo.offers.map((item) => {
        if (item.id === offerId) return offer
        if (completed && item.status === 'NA_CEKANJU') return { ...item, status: 'OTKAZANA' }
        return item
      }),
    },
  }
}
