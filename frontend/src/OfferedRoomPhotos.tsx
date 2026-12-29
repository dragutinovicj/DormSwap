import { useState } from 'react'
import { Image } from 'lucide-react'
import { isPreview } from './authApi'
import { loadOfferedRoomPhotos } from './offersApi'
import type { RoomPhoto } from './roomApi'
import { RoomPhotoGallery } from './RoomPhotoGallery'

export function OfferedRoomPhotos({ offerId, previewPhotos = [] }: {
  offerId: number
  previewPhotos?: RoomPhoto[]
}) {
  const [photos, setPhotos] = useState<RoomPhoto[] | null>(null)
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState('')
  const [broken, setBroken] = useState(false)
  const [revision, setRevision] = useState(0)

  async function loadPhotos() {
    setLoading(true)
    setError('')
    try {
      setPhotos(isPreview ? previewPhotos : await loadOfferedRoomPhotos(offerId))
      setBroken(false)
      setRevision((previous) => previous + 1)
    } catch (failure) {
      setError(failure instanceof Error ? failure.message : 'Fotografije trenutno nisu dostupne.')
    } finally {
      setLoading(false)
    }
  }

  return (
    <div className="offer-photos">
      {error && <p className="form-message error" role="alert">{error}</p>}
      {(photos === null || photos.length === 0 || broken || error) && (
        <button className="button button-outline" type="button" disabled={loading} onClick={loadPhotos}>
          <Image size={17} aria-hidden="true" />
          {loading ? 'Učitavanje fotografija…' : photos !== null || error ? 'Učitaj fotografije ponovo' : 'Pogledaj fotografije'}
        </button>
      )}
      {photos?.length === 0 && <p className="room-muted" role="status">Za ovu sobu još nema fotografija.</p>}
      {photos && photos.length > 0 && (
        <RoomPhotoGallery key={revision} photos={photos} label="Fotografije ponuđene sobe"
          onPhotoError={() => setBroken(true)} />
      )}
    </div>
  )
}
