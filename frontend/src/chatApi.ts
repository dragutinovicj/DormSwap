import { checkApiResponse, springPath, springRequest, studentCsrfToken } from './authApi'

export type ChatMessage = {
  id: number
  posiljalacId: number
  posiljalacIme?: string
  posiljalacPrezime?: string
  tekst: string
  vremeSlanja: string
}

export type ChatPage = {
  poruke: ChatMessage[]
  imaStarijih: boolean
}

type LiveChatEvent = {
  chatId: number
  ponudaId: number
  clanovi: { studentId: number; ime: string; prezime: string }[]
  poruka: ChatMessage
}

export function subscribeToChat(studentId: number, onMessage: (event: LiveChatEvent) => void, onReady: () => void) {
  const source = new EventSource(springPath('/api/v1/chatovi/dogadjaji'))
  source.addEventListener('spreman', (event: MessageEvent<string>) => {
    if (Number(event.data) === studentId) onReady()
    else source.close()
  })
  source.addEventListener('poruka', (event: MessageEvent<string>) => {
    let message: Partial<LiveChatEvent> | null
    try {
      message = JSON.parse(event.data)
    } catch {
      return
    }
    if (!message || !Number.isSafeInteger(message.chatId) || !Number.isSafeInteger(message.ponudaId)
      || !isChatMessage(message.poruka) || message.poruka.posiljalacId === studentId
      || !Array.isArray(message.clanovi) || !message.clanovi.every((clan) =>
        clan && Number.isSafeInteger(clan.studentId) && typeof clan.ime === 'string' && typeof clan.prezime === 'string')
      || !message.clanovi.some((clan) => clan.studentId === studentId)) return
    onMessage(message as LiveChatEvent)
  })
  return () => source.close()
}

export const maxMessageLength = 2000
export const messagePageSize = 20
const jsonHeaders = { Accept: 'application/json' }

function messagesPath(chatId: number) {
  return `/api/v1/chatovi/${chatId}/poruke`
}

function isChatMessage(value: unknown): value is ChatMessage {
  if (!value || typeof value !== 'object') return false
  const message = value as Partial<ChatMessage>
  return Number.isSafeInteger(message.id) && Number.isSafeInteger(message.posiljalacId)
    && typeof message.tekst === 'string' && typeof message.vremeSlanja === 'string'
}

function checkChatResponse(response: Response, message: string) {
  if (response.status === 403) {
    throw new Error('Pristup četu je odbijen. Proveri prijavu i da li si učesnik razmene.')
  }
  checkApiResponse(response, message)
}

export async function openOfferChat(offerId: number, studentId: number): Promise<number> {
  const response = await springRequest(`/api/v1/ponude/${offerId}/chat`, {
    method: 'POST',
    headers: { ...jsonHeaders, 'X-CSRF-TOKEN': await studentCsrfToken(studentId) },
  })
  checkChatResponse(response, 'Grupni čet nije otvoren.')
  const data = await response.json()
  if (!Number.isSafeInteger(data?.chatId) || data.chatId <= 0) {
    throw new Error('Grupni čet trenutno nije dostupan.')
  }
  return data.chatId
}

export async function loadChatMessages(chatId: number, page: number): Promise<ChatPage> {
  const query = new URLSearchParams({ page: String(page), size: String(messagePageSize) })
  const response = await springRequest(`${messagesPath(chatId)}?${query}`, { headers: jsonHeaders })
  checkChatResponse(response, 'Poruke trenutno nisu dostupne.')
  const data = await response.json()
  if (!Array.isArray(data?.poruke) || !data.poruke.every(isChatMessage) || typeof data.imaStarijih !== 'boolean') {
    throw new Error('Spisak poruka nije u očekivanom formatu.')
  }
  return data
}

export async function sendChatMessage(chatId: number, text: string, studentId: number): Promise<ChatMessage> {
  const response = await springRequest(messagesPath(chatId), {
    method: 'POST',
    headers: {
      ...jsonHeaders,
      'Content-Type': 'application/json',
      'X-CSRF-TOKEN': await studentCsrfToken(studentId),
    },
    body: JSON.stringify({ tekst: text }),
  })
  if (response.status === 400) {
    throw new Error(`Unesi poruku od 1 do ${maxMessageLength} znakova.`)
  }
  checkChatResponse(response, 'Poruka nije poslata.')
  const message: unknown = await response.json()
  if (!isChatMessage(message)) {
    throw new Error('Poruka je poslata, ali trenutno ne može da se prikaže.')
  }
  return message
}
