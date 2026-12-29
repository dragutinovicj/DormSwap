import { AuthHttpError, checkApiResponse, springRequest, studentCsrfToken } from './authApi'

export type ExchangeRequestInput = {
  zeljeniDomId: number
  zeljeniBrojKreveta: number
  spremanDaDoplati: boolean
}

export type ExchangeRequest = ExchangeRequestInput & {
  id: number
  status: string
}

const requestsPath = '/api/v1/zahtevi'
const jsonHeaders = { Accept: 'application/json' }

export async function loadExchangeRequests(): Promise<ExchangeRequest[]> {
  const response = await springRequest(requestsPath + '/moji', { headers: jsonHeaders })
  checkApiResponse(response, 'Zahtevi za zamenu trenutno nisu dostupni.')
  const requests = await response.json()
  if (!Array.isArray(requests)) throw new Error('Spisak zahteva nije u očekivanom formatu.')
  return requests
}

export async function createExchangeRequest(input: ExchangeRequestInput, studentId: number): Promise<void> {
  const response = await springRequest(requestsPath, {
    method: 'POST',
    headers: {
      ...jsonHeaders,
      'Content-Type': 'application/json',
      'X-CSRF-TOKEN': await studentCsrfToken(studentId),
    },
    body: JSON.stringify(input),
  })
  if (response.status === 409) {
    throw new Error('Zahtev nije prihvaćen. Proveri evidentiranu sobu i postojeće zahteve.')
  }
  checkApiResponse(response, 'Zahtev nije poslat. Proveri izabrani dom i broj kreveta.')
}

export async function withdrawExchangeRequest(id: number, studentId: number): Promise<void> {
  const response = await springRequest(`${requestsPath}/${id}`, {
    method: 'DELETE',
    headers: { ...jsonHeaders, 'X-CSRF-TOKEN': await studentCsrfToken(studentId) },
  })
  if (response.status === 404 || response.status === 409) {
    throw new AuthHttpError(response.status, 'Zahtev trenutno ne može da se povuče.')
  }
  checkApiResponse(response, 'Zahtev nije povučen. Pokušaj ponovo.')
}
