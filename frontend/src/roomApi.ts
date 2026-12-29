import { checkApiResponse, springRequest, studentCsrfToken } from './authApi'

export type DormOption = {
  id: number
  naziv: string
  oznakaBloka: string | null
  kategorija: string
}

export type RoomInput = {
  domId: number
  brojSobe: string
  brojKreveta: number
  opis: string
}

export type Room = Omit<RoomInput, 'opis'> & { id: number; opis: string | null }
export type RoomPhoto = { id: number; url: string }

const roomPath = '/api/v1/studenti/me/soba'
const photosPath = roomPath + '/fotografije'
const jsonHeaders = { Accept: 'application/json' }

export async function loadDorms(): Promise<DormOption[]> {
  const response = await springRequest('/api/v1/domovi', { headers: jsonHeaders })
  checkApiResponse(response, 'Spisak domova trenutno nije dostupan.')
  return response.json()
}

export async function loadCurrentRoom(): Promise<Room | null> {
  const response = await springRequest(roomPath, { headers: jsonHeaders })
  if (response.status === 404) return null
  checkApiResponse(response, 'Podaci o sobi trenutno nisu dostupni.')
  return response.json()
}

export function saveRoom(room: RoomInput, studentId: number): Promise<Room> {
  return writeRoom(room, studentId, 'POST')
}

export function updateRoom(room: RoomInput, studentId: number): Promise<Room> {
  return writeRoom(room, studentId, 'PUT')
}

async function writeRoom(room: RoomInput, studentId: number, method: 'POST' | 'PUT'): Promise<Room> {
  const token = await studentCsrfToken(studentId)
  const response = await springRequest(roomPath, {
    method,
    headers: {
      ...jsonHeaders,
      'Content-Type': 'application/json',
      'X-CSRF-TOKEN': token,
    },
    body: JSON.stringify(room),
  })
  if (method === 'PUT' && response.status === 405) {
    throw new Error('Izmena sobe trenutno nije dostupna.')
  }
  if (response.status === 409) {
    throw new Error(method === 'PUT'
      ? 'Izmena nije prihvaćena zbog postojećih podataka o sobi ili razmeni.'
      : 'Soba ne može da se evidentira. Proveri trenutnu sobu na profilu.')
  }
  checkApiResponse(response, 'Soba nije sačuvana. Proveri unete podatke i pokušaj ponovo.')
  return response.json()
}

export async function loadRoomPhotos(): Promise<RoomPhoto[]> {
  const response = await springRequest(photosPath, { headers: jsonHeaders })
  checkApiResponse(response, 'Fotografije trenutno nisu dostupne.')
  return response.json()
}

export async function deleteRoomPhoto(photoId: number, studentId: number): Promise<void> {
  const response = await springRequest(`${photosPath}/${photoId}`, {
    method: 'DELETE',
    headers: { ...jsonHeaders, 'X-CSRF-TOKEN': await studentCsrfToken(studentId) },
  })
  if (response.status === 404) throw new Error('Fotografija više nije dostupna u trenutnoj sobi.')
  if (response.status === 409) throw new Error('Proveri koja je soba evidentirana na tvom profilu.')
  checkApiResponse(response, 'Fotografija trenutno ne može da se obriše. Pokušaj ponovo.')
}

export async function uploadRoomPhoto(file: File, studentId: number): Promise<void> {
  const token = await studentCsrfToken(studentId)
  const body = new FormData()
  body.append('fajl', file)
  const response = await springRequest(photosPath, {
    method: 'POST',
    headers: { ...jsonHeaders, 'X-CSRF-TOKEN': token },
    body,
  })
  if (response.status === 413) throw new Error('Fotografija je prevelika. Izaberi sliku do 2 MB.')
  if (response.status === 400 || response.status === 415) {
    throw new Error('Fotografija ne može da se učita. Izaberi drugu JPG ili PNG sliku.')
  }
  if (response.status === 422) throw new Error('Fotografija ima previše piksela. Smanji rezoluciju i pokušaj ponovo.')
  if (response.status === 404 || response.status === 409) throw new Error('Proveri da li je soba sačuvana i pokušaj ponovo.')
  if (response.status === 502) throw new Error('Servis za fotografije trenutno ne prima otpremanje. Pokušaj ponovo kasnije.')
  checkApiResponse(response, 'Fotografija trenutno ne može da se doda. Pokušaj ponovo za koji trenutak.')
}
