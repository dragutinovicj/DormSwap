import { useId, useRef, useState, type KeyboardEvent } from 'react'
import { ChevronLeft, ChevronRight, X } from 'lucide-react'
import type { RoomPhoto } from './roomApi'
import './roomPhotoGallery.css'

type PhotoSelection = { id: number; index: number }

export function RoomPhotoGallery({ photos, label, onDelete, deleteDisabled, onPhotoError }: {
  photos: RoomPhoto[]
  label: string
  onDelete?: (photo: RoomPhoto) => void
  deleteDisabled?: boolean
  onPhotoError?: () => void
}) {
  const [selection, setSelection] = useState<PhotoSelection | null>(null)
  const [failedPhotos, setFailedPhotos] = useState<Set<string>>(() => new Set())
  const [previewOpen, setPreviewOpen] = useState(false)
  const previewDialog = useRef<HTMLDialogElement>(null)
  const previewTitle = useId()
  const found = photos.findIndex((photo) => photo.id === selection?.id)
  const index = found < 0 ? Math.min(selection?.index ?? 0, photos.length - 1) : found
  const photo = photos[index]

  if (!photo) return null

  const count = photos.length
  const description = `Fotografija ${index + 1} od ${count}`
  const failed = failedPhotos.has(photo.url)

  function move(step: number) {
    const next = (index + step + count) % count
    setSelection({ id: photos[next].id, index: next })
  }

  function navigate(event: KeyboardEvent<HTMLElement>) {
    if (count < 2 || (event.key !== 'ArrowLeft' && event.key !== 'ArrowRight')) return
    event.preventDefault()
    event.stopPropagation()
    move(event.key === 'ArrowLeft' ? -1 : 1)
  }

  function markFailed() {
    setFailedPhotos((previous) => new Set(previous).add(photo.url))
    onPhotoError?.()
  }

  function openPreview() {
    setPreviewOpen(true)
    previewDialog.current?.showModal()
  }

  const navigation = count > 1 && (
    <div className="room-photo-navigation" role="group" aria-label="Listanje fotografija">
      <button type="button" aria-label="Prethodna fotografija" onClick={() => move(-1)}>
        <ChevronLeft size={20} aria-hidden="true" />
      </button>
      <span aria-live="polite" aria-atomic="true">{description}</span>
      <button type="button" aria-label="Sledeća fotografija" onClick={() => move(1)}>
        <ChevronRight size={20} aria-hidden="true" />
      </button>
    </div>
  )

  return (
    <section className="room-photo-gallery" aria-label={label} onKeyDown={navigate}>
      <div className="room-photo-frame">
        {failed ? (
          <p className="room-photo-unavailable" role="status">Fotografija ne može da se prikaže.</p>
        ) : (
          <button className="room-photo-preview" type="button"
            aria-label={`Uvećaj fotografiju ${index + 1}`} onClick={openPreview}>
            <img src={photo.url} alt={description} onError={markFailed} />
          </button>
        )}
        {onDelete && (
          <button type="button" className="room-photo-delete" aria-label={`Obriši fotografiju ${index + 1}`}
            disabled={deleteDisabled} onClick={() => onDelete(photo)}>
            <X size={19} strokeWidth={2.6} aria-hidden="true" />
          </button>
        )}
      </div>
      {navigation}
      <dialog className="room-photo-preview-dialog" ref={previewDialog} aria-labelledby={previewTitle}
        onClose={() => setPreviewOpen(false)}>
        <div className="dialog-body">
          <button className="dialog-close icon-button" type="button" aria-label="Zatvori uvećani prikaz"
            onClick={() => previewDialog.current?.close()}>
            <X size={20} aria-hidden="true" />
          </button>
          <h2 id={previewTitle}>Fotografija sobe</h2>
          {previewOpen && (failed ? (
            <p role="status">Fotografija ne može da se prikaže.</p>
          ) : (
            <img className="room-photo-full" src={photo.url} alt={description} onError={markFailed} />
          ))}
          {navigation}
        </div>
      </dialog>
    </section>
  )
}
